package fr.epita.equipe.itadaki.dto;

import java.time.Instant;
import java.util.List;

import fr.epita.equipe.itadaki.entity.AnalysisSource;

/** Une estimation nutritionnelle (objet {@code Analysis}). */
public record AnalysisResponse(
		Long id,
		int attempt,
		AnalysisSource source,
		String feedback,
		String dishName,
		List<IngredientResponse> ingredients,
		double carbsG,
		double fatG,
		double proteinG,
		int calories,
		Double confidence,
		String comment,
		Instant createdAt,
		int balanceScore,
		String balanceLabel) {
}
