package fr.epita.equipe.itadaki.service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import fr.epita.equipe.itadaki.ai.AiDishAnalysis;
import fr.epita.equipe.itadaki.ai.DishAnalyzer;
import fr.epita.equipe.itadaki.ai.DishPhoto;
import fr.epita.equipe.itadaki.dto.CorrectionRequest;
import fr.epita.equipe.itadaki.dto.MealResponse;
import fr.epita.equipe.itadaki.dto.MealSummaryResponse;
import fr.epita.equipe.itadaki.dto.PageResponse;
import fr.epita.equipe.itadaki.dto.PhotoContent;
import fr.epita.equipe.itadaki.entity.Analysis;
import fr.epita.equipe.itadaki.entity.AnalysisSource;
import fr.epita.equipe.itadaki.entity.Ingredient;
import fr.epita.equipe.itadaki.entity.Meal;
import fr.epita.equipe.itadaki.exception.InvalidPhotoException;
import fr.epita.equipe.itadaki.exception.MealNotFoundException;
import fr.epita.equipe.itadaki.exception.NotFoodException;
import fr.epita.equipe.itadaki.mapper.MealMapper;
import fr.epita.equipe.itadaki.repository.MealRepository;
import fr.epita.equipe.itadaki.storage.ImageType;
import fr.epita.equipe.itadaki.storage.PhotoStorage;

/** Logique métier des repas : analyse d'une photo, consultation. */
@Service
public class MealService {

	private final MealRepository repository;
	private final DishAnalyzer analyzer;
	private final PhotoStorage storage;
	private final MealMapper mapper;
	private final TransactionTemplate tx;

	public MealService(MealRepository repository, DishAnalyzer analyzer, PhotoStorage storage, MealMapper mapper,
			PlatformTransactionManager transactionManager) {
		this.repository = repository;
		this.analyzer = analyzer;
		this.storage = storage;
		this.mapper = mapper;
		this.tx = new TransactionTemplate(transactionManager);
	}

	/**
	 * Analyse une photo et enregistre le repas. Volontairement sans transaction englobante : l'appel à
	 * l'IA dure plusieurs secondes et ne doit pas garder une connexion à la base ouverte. Si l'IA
	 * échoue ou juge que ce n'est pas de la nourriture, rien n'est enregistré.
	 */
	public MealResponse create(byte[] photoBytes, Instant eatenAt, String hint) {
		ImageType type = detectImage(photoBytes);
		AiDishAnalysis ai = analyzer.analyze(new DishPhoto(photoBytes, type.contentType()), blankToNull(hint));
		if (!ai.food()) {
			throw new NotFoodException(ai.comment());
		}

		String photoKey = storage.store(photoBytes, type);
		try {
			Meal meal = new Meal(photoKey, type.contentType(), eatenAt);
			meal.addAnalysis(toAnalysis(ai, AnalysisSource.AI, null));
			return mapper.toResponse(repository.save(meal));
		}
		catch (RuntimeException e) {
			storage.delete(photoKey);
			throw e;
		}
	}

	// Meme principe que create : l'appel a l'IA se fait entre deux courtes transactions
	public MealResponse reanalyze(Long id, String feedback) {
		String cleanFeedback = feedback.strip();
		ReanalysisInput input = tx.execute(status -> {
			Meal meal = findMeal(id);
			return new ReanalysisInput(meal.getPhotoKey(), meal.getPhotoContentType(),
					describe(meal.currentAnalysis()));
		});
		DishPhoto photo = new DishPhoto(storage.load(input.photoKey()), input.photoContentType());
		AiDishAnalysis ai = analyzer.reanalyze(photo, input.previousAnalysis(), cleanFeedback);
		if (!ai.food()) {
			throw new NotFoodException(ai.comment());
		}
		return tx.execute(status -> addAnalysis(id, toAnalysis(ai, AnalysisSource.AI_WITH_FEEDBACK, cleanFeedback)));
	}

	// Correction manuelle : pas d'IA, les kcal sont recalculees a partir des macros saisies
	@Transactional
	public MealResponse correct(Long id, CorrectionRequest request) {
		List<Ingredient> ingredients = request.ingredients() == null ? List.of()
				: request.ingredients()
					.stream()
					.map(i -> new Ingredient(i.name().strip(),
							i.quantityG() == null ? null : NutritionCalculator.round1(i.quantityG()), null, null, null))
					.toList();
		Analysis analysis = new Analysis(AnalysisSource.USER, null, request.dishName().strip(), ingredients,
				NutritionCalculator.fromMacros(request.carbsG(), request.fatG(), request.proteinG()), null, null);
		return addAnalysis(id, analysis);
	}

	@Transactional(readOnly = true)
	public PageResponse<MealSummaryResponse> list(LocalDate from, LocalDate to, int page, int size) {
		DateRange range = DateRange.optional(from, to);
		return PageResponse.of(repository.findSummaries(range.start(), range.end(), PageRequest.of(page, size)),
				mapper::toSummary);
	}

	// La photo n'est supprimee qu'une fois la suppression en base validee
	public void delete(Long id) {
		String photoKey = tx.execute(status -> {
			Meal meal = repository.findById(id).orElseThrow(() -> new MealNotFoundException(id));
			repository.delete(meal);
			return meal.getPhotoKey();
		});
		storage.delete(photoKey);
	}

	@Transactional(readOnly = true)
	public MealResponse get(Long id) {
		return mapper.toResponse(findMeal(id));
	}

	@Transactional(readOnly = true)
	public PhotoContent getPhoto(Long id) {
		Meal meal = repository.findById(id).orElseThrow(() -> new MealNotFoundException(id));
		return new PhotoContent(storage.load(meal.getPhotoKey()), meal.getPhotoContentType());
	}

	private record ReanalysisInput(String photoKey, String photoContentType, String previousAnalysis) {
	}

	private MealResponse addAnalysis(Long id, Analysis analysis) {
		Meal meal = findMeal(id);
		meal.addAnalysis(analysis);
		repository.flush();
		return mapper.toResponse(meal);
	}

	// Resume de l'analyse contestee, renvoye a l'IA avec la correction de l'utilisateur
	static String describe(Analysis analysis) {
		String ingredients = analysis.getIngredients()
			.stream()
			.map(i -> i.getQuantityG() == null ? i.getName() : i.getName() + " (" + i.getQuantityG() + " g)")
			.collect(Collectors.joining(", "));
		return "Plat : " + analysis.getDishName() + "\n"
				+ "Ingrédients : " + (ingredients.isEmpty() ? "non précisés" : ingredients) + "\n"
				+ "Totaux : glucides " + analysis.getCarbsG() + " g, lipides " + analysis.getFatG()
				+ " g, protéines " + analysis.getProteinG() + " g, " + analysis.getCalories() + " kcal";
	}

	private Meal findMeal(Long id) {
		return repository.findWithAnalysesById(id).orElseThrow(() -> new MealNotFoundException(id));
	}

	private static Analysis toAnalysis(AiDishAnalysis ai, AnalysisSource source, String feedback) {
		List<Ingredient> ingredients = ai.ingredients()
			.stream()
			.map(i -> new Ingredient(i.name().strip(), NutritionCalculator.round1(i.quantityG()),
					NutritionCalculator.round1(i.carbsG()), NutritionCalculator.round1(i.fatG()),
					NutritionCalculator.round1(i.proteinG())))
			.toList();
		return new Analysis(source, feedback, ai.dishName().strip(), ingredients,
				NutritionCalculator.sum(ingredients), ai.confidence(), ai.comment());
	}

	private static ImageType detectImage(byte[] bytes) {
		if (bytes == null || bytes.length == 0) {
			throw new InvalidPhotoException("La photo est vide.");
		}
		return ImageType.detect(bytes)
			.orElseThrow(() -> new InvalidPhotoException("Format non pris en charge : envoyez une image JPEG, PNG ou WebP."));
	}

	private static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value.strip();
	}
}
