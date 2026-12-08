package fr.epita.equipe.itadaki.dto;

import java.time.Instant;
import java.util.List;

/** Un repas et toutes ses analyses (objet {@code Meal} ). */
public record MealResponse(
		Long id,
		String photoUrl,
		Instant eatenAt,
		Instant createdAt,
		AnalysisResponse current,
		List<AnalysisResponse> analyses) {
}
