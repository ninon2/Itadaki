package fr.epita.equipe.itadaki.mapper;

import java.util.List;

import org.springframework.stereotype.Component;

import fr.epita.equipe.itadaki.dto.AnalysisResponse;
import fr.epita.equipe.itadaki.dto.IngredientResponse;
import fr.epita.equipe.itadaki.dto.MealResponse;
import fr.epita.equipe.itadaki.dto.MealSummaryResponse;
import fr.epita.equipe.itadaki.repository.MealSummaryView;
import fr.epita.equipe.itadaki.service.MealBalance;
import fr.epita.equipe.itadaki.entity.Analysis;
import fr.epita.equipe.itadaki.entity.Meal;

/** Entités -> DTO de l'API. A appeler dans une transaction (collections chargées à la demande). */
@Component
public class MealMapper {

	public MealResponse toResponse(Meal meal) {
		List<AnalysisResponse> analyses = meal.getAnalyses().stream().map(this::toResponse).toList();
		return new MealResponse(meal.getId(), photoUrl(meal.getId()), meal.getEatenAt(), meal.getCreatedAt(),
				analyses.getLast(), analyses);
	}

	public AnalysisResponse toResponse(Analysis a) {
		List<IngredientResponse> ingredients = a.getIngredients()
			.stream()
			.map(i -> new IngredientResponse(i.getName(), i.getQuantityG()))
			.toList();
		MealBalance.Balance balance = MealBalance.of(a.getCarbsG(), a.getFatG(), a.getProteinG());
		return new AnalysisResponse(a.getId(), a.getAttempt(), a.getSource(), a.getFeedback(), a.getDishName(),
				ingredients, a.getCarbsG(), a.getFatG(), a.getProteinG(), a.getCalories(), a.getConfidence(),
				a.getComment(), a.getCreatedAt(), balance.score(), balance.label());
	}

	public MealSummaryResponse toSummary(MealSummaryView view) {
		return new MealSummaryResponse(view.id(), photoUrl(view.id()), view.eatenAt(), view.dishName(),
				view.calories(), view.carbsG(), view.fatG(), view.proteinG(), view.attempts());
	}

	public static String photoUrl(Long mealId) {
		return "/api/meals/" + mealId + "/photo";
	}
}
