package fr.epita.equipe.itadaki.service;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import fr.epita.equipe.itadaki.dto.DailyStatsResponse;

/**
 * Outils que le coach nutritionnel peut appeler (Spring AI tool calling). Ils lisent les vraies données :
 * l'IA ne doit pas inventer de chiffres. Les jours sont calculés en heure de Paris.
 */
@Component
public class CoachTools {

	/** Résumé de la semaine, calculé ici pour que l'IA n'ait pas à additionner. */
	public record WeekSummary(List<DailyStatsResponse> days, int totalCalories, int averageCaloriesPerDay) {
	}

	/** {@code dailyCalories} est null quand l'utilisateur n'a pas défini d'objectif. */
	public record DailyGoal(boolean defined, Integer dailyCalories) {
	}

	private final StatsService stats;
	private final GoalService goals;

	public CoachTools(StatsService stats, GoalService goals) {
		this.stats = stats;
		this.goals = goals;
	}

	/** Jour courant en heure de Paris. */
	public LocalDate today() {
		return LocalDate.now(DateRange.ZONE);
	}

	@Tool(name = "getDailyTotals", description = """
			Retourne ce que l'utilisateur a consommé un jour donné : nombre de repas, calories (kcal), glucides,
			lipides et protéines (en grammes). Un jour sans repas renvoie des zéros.""")
	public DailyStatsResponse getDailyTotals(
			@ToolParam(description = "Jour au format AAAA-MM-JJ, par exemple 2026-12-09") String date) {
		LocalDate day;
		try {
			day = LocalDate.parse(date.strip());
		}
		catch (DateTimeParseException e) {
			throw new IllegalArgumentException("Date invalide « " + date + " » : le format attendu est AAAA-MM-JJ.");
		}
		return stats.daily(day, day).getFirst();
	}

	@Tool(name = "getWeekSummary", description = """
			Retourne la consommation des 7 derniers jours (aujourd'hui compris) jour par jour, avec le total de
			calories de la semaine et la moyenne par jour.""")
	public WeekSummary getWeekSummary() {
		LocalDate end = today();
		List<DailyStatsResponse> days = stats.daily(end.minusDays(6), end);
		int total = days.stream().mapToInt(DailyStatsResponse::calories).sum();
		return new WeekSummary(days, total, Math.round(total / 7f));
	}

	@Tool(name = "getDailyGoal", description = """
			Retourne l'objectif calorique quotidien de l'utilisateur, en kcal, ou indique qu'il n'en a pas défini.""")
	public DailyGoal getDailyGoal() {
		return goals.dailyCalories().map(kcal -> new DailyGoal(true, kcal)).orElse(new DailyGoal(false, null));
	}
}
