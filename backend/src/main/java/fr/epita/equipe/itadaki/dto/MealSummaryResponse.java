package fr.epita.equipe.itadaki.dto;

import java.time.Instant;

public record MealSummaryResponse(
		Long id,
		String photoUrl,
		Instant eatenAt,
		String dishName,
		int calories,
		double carbsG,
		double fatG,
		double proteinG,
		int attempts) {
}
