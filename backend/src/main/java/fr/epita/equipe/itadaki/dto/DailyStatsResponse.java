package fr.epita.equipe.itadaki.dto;

import java.time.LocalDate;

public record DailyStatsResponse(
		LocalDate date,
		int mealCount,
		int calories,
		double carbsG,
		double fatG,
		double proteinG) {
}
