package fr.epita.equipe.itadaki.service;

import java.time.Instant;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import fr.epita.equipe.itadaki.ai.AiDishAnalysis;
import fr.epita.equipe.itadaki.ai.DishAnalyzer;
import fr.epita.equipe.itadaki.ai.DishPhoto;
import fr.epita.equipe.itadaki.dto.MealResponse;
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

	public MealService(MealRepository repository, DishAnalyzer analyzer, PhotoStorage storage, MealMapper mapper) {
		this.repository = repository;
		this.analyzer = analyzer;
		this.storage = storage;
		this.mapper = mapper;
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

	@Transactional(readOnly = true)
	public MealResponse get(Long id) {
		return mapper.toResponse(findMeal(id));
	}

	@Transactional(readOnly = true)
	public PhotoContent getPhoto(Long id) {
		Meal meal = repository.findById(id).orElseThrow(() -> new MealNotFoundException(id));
		return new PhotoContent(storage.load(meal.getPhotoKey()), meal.getPhotoContentType());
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
