package fr.epita.equipe.itadaki.repository;

import java.time.Instant;

// Projection : un repas et son analyse courante, sans charger les entites
public record MealSummaryView(
		Long id,
		Instant eatenAt,
		String dishName,
		int calories,
		double carbsG,
		double fatG,
		double proteinG,
		int attempts) {
}
