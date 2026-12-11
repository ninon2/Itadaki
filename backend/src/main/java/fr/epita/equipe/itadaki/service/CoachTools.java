package fr.epita.equipe.itadaki.service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import fr.epita.equipe.itadaki.dto.DailyStatsResponse;
import fr.epita.equipe.itadaki.dto.HydrationResponse;
import fr.epita.equipe.itadaki.dto.WeeklyChallengesResponse;
import fr.epita.equipe.itadaki.dto.WeightEntryResponse;
import fr.epita.equipe.itadaki.repository.MealSummaryView;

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

	/** Un repas du jour ; l'heure est en heure de Paris. */
	public record CoachMeal(String time, String dishName, int calories, double carbsG, double fatG, double proteinG,
			int balanceScore) {
	}

	/** Historique du poids : pesées, dernier poids et variation entre la première et la dernière pesée. */
	public record WeightSummary(List<WeightEntryResponse> entries, Double latestKg, Double changeKg) {
	}

	/** Répartition des macros sur une période : grammes, et part des calories apportée par chacune. */
	public record MacroBreakdown(int days, int mealCount, int totalCalories, double carbsG, double fatG,
			double proteinG, int carbsPercent, int fatPercent, int proteinPercent) {
	}

	/** Jours les plus et les moins caloriques de la semaine (jours sans repas ignorés), null si aucun repas. */
	public record Extremes(DailyStatsResponse highest, DailyStatsResponse lowest) {
	}

	static final int GOAL_MIN = 800;
	static final int GOAL_MAX = 6000;
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

	private final StatsService stats;
	private final GoalService goals;
	private final HydrationService hydration;
	private final WeightService weights;
	private final ChallengeService challenges;

	public CoachTools(StatsService stats, GoalService goals, HydrationService hydration, WeightService weights,
			ChallengeService challenges) {
		this.stats = stats;
		this.goals = goals;
		this.hydration = hydration;
		this.weights = weights;
		this.challenges = challenges;
	}

	/** Jour courant en heure de Paris. */
	public LocalDate today() {
		return LocalDate.now(DateRange.ZONE);
	}

	/**
	 * Résumé exact des données de l'utilisateur, injecté dans la consigne à chaque question : le modèle dispose
	 * ainsi des vrais chiffres sans dépendre d'un appel d'outil, ce qui limite les réponses inventées.
	 */
	public String contextSummary() {
		LocalDate end = today();
		List<DailyStatsResponse> week = stats.daily(end.minusDays(6), end);
		StringBuilder sb = new StringBuilder();
		sb.append("- Objectif quotidien : ")
			.append(goals.dailyCalories().map(kcal -> kcal + " kcal").orElse("non défini"))
			.append('\n');
		List<MealSummaryView> todayMeals = stats.mealsOfDay(end);
		sb.append("- Repas d'aujourd'hui (").append(end).append(") : ");
		if (todayMeals.isEmpty()) {
			sb.append("aucun repas enregistré\n");
		}
		else {
			sb.append('\n');
			for (MealSummaryView meal : todayMeals) {
				CoachMeal m = toCoachMeal(meal);
				sb.append("    ").append(m.time()).append(" ").append(m.dishName()).append(" : ").append(m.calories())
					.append(" kcal\n");
			}
		}
		int eatenToday = week.isEmpty() ? 0 : week.getLast().calories();
		goals.dailyCalories().ifPresent(goal -> sb.append(eatenToday <= goal
				? "- Aujourd'hui : " + eatenToday + " kcal consommées, il reste " + (goal - eatenToday) + " kcal\n"
				: "- Aujourd'hui : " + eatenToday + " kcal consommées, objectif dépassé de " + (eatenToday - goal)
						+ " kcal (il ne reste rien)\n"));
		sb.append("- Les 7 derniers jours (date : repas, calories, glucides g / lipides g / protéines g) :\n");
		for (DailyStatsResponse d : week) {
			sb.append("    ").append(d.date()).append(" : ").append(d.mealCount()).append(" repas, ").append(d.calories())
				.append(" kcal, ").append(d.carbsG()).append(" / ").append(d.fatG()).append(" / ").append(d.proteinG())
				.append('\n');
		}
		int total = week.stream().mapToInt(DailyStatsResponse::calories).sum();
		long withMeals = week.stream().filter(d -> d.mealCount() > 0).count();
		sb.append("- Total sur 7 jours : ").append(total).append(" kcal. Jours avec repas : ").append(withMeals);
		if (withMeals > 0) {
			sb.append(". Moyenne par jour avec repas : ").append(Math.round(total / (float) withMeals)).append(" kcal");
		}
		MacroBreakdown macros = breakdown(week);
		if (macros.mealCount() > 0) {
			sb.append("\n- Répartition des calories sur 7 jours : glucides ").append(macros.carbsPercent())
				.append(" %, lipides ").append(macros.fatPercent()).append(" %, protéines ").append(macros.proteinPercent())
				.append(" % (").append(macros.carbsG()).append(" g / ").append(macros.fatG()).append(" g / ")
				.append(macros.proteinG()).append(" g)");
		}
		sb.append("\n- Eau aujourd'hui : ").append(hydration.glasses(end)).append(" verres sur ")
			.append(HydrationService.GOAL_GLASSES);
		WeightSummary weight = weightSummary(30);
		if (weight.latestKg() == null) {
			sb.append("\n- Poids : aucune pesée enregistrée");
		}
		else {
			sb.append("\n- Poids : dernière pesée ").append(weight.latestKg()).append(" kg");
			if (weight.entries().size() > 1) {
				sb.append(", variation sur 30 jours : ").append(weight.changeKg() > 0 ? "+" : "").append(weight.changeKg())
					.append(" kg");
			}
		}
		sb.append("\n- Défis de la semaine :");
		for (var challenge : challenges.currentWeek().challenges()) {
			sb.append("\n    ").append(challenge.title()).append(" : ").append(challenge.current()).append("/")
				.append(challenge.target()).append(challenge.completed() ? " (réussi)" : "");
		}
		sb.append("\n- Ne recalcule jamais un reste ou un pourcentage : utilise les valeurs ci-dessus.");
		return sb.toString();
	}

	@Tool(name = "getDailyTotals", description = """
			Retourne ce que l'utilisateur a consommé un jour donné : nombre de repas, calories (kcal), glucides,
			lipides et protéines (en grammes). Un jour sans repas renvoie des zéros.""")
	public DailyStatsResponse getDailyTotals(
			@ToolParam(description = "Jour au format AAAA-MM-JJ, par exemple 2026-12-09") String date) {
		LocalDate day = parse(date);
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

	@Tool(name = "getMealsOfDay", description = """
			Retourne la liste des repas d'un jour donné, du plus ancien au plus récent : heure (Paris), plat,
			calories, glucides, lipides et protéines. À utiliser pour savoir ce que l'utilisateur a mangé.""")
	public List<CoachMeal> getMealsOfDay(
			@ToolParam(description = "Jour au format AAAA-MM-JJ, par exemple 2026-12-09") String date) {
		return stats.mealsOfDay(parse(date))
			.stream()
			.map(CoachTools::toCoachMeal)
			.toList();
	}

	@Tool(name = "getMacroBreakdown", description = """
			Retourne la répartition des macronutriments sur les N derniers jours (aujourd'hui compris) : total en
			grammes et part des calories apportée par les glucides, les lipides et les protéines (en pourcentage).""")
	public MacroBreakdown getMacroBreakdown(
			@ToolParam(description = "Nombre de jours à analyser, entre 1 et 31") int days) {
		int n = Math.max(1, Math.min(days, 31));
		LocalDate end = today();
		return breakdown(stats.daily(end.minusDays(n - 1L), end));
	}

	private static MacroBreakdown breakdown(List<DailyStatsResponse> list) {
		double carbs = list.stream().mapToDouble(DailyStatsResponse::carbsG).sum();
		double fat = list.stream().mapToDouble(DailyStatsResponse::fatG).sum();
		double protein = list.stream().mapToDouble(DailyStatsResponse::proteinG).sum();
		int calories = list.stream().mapToInt(DailyStatsResponse::calories).sum();
		int meals = list.stream().mapToInt(DailyStatsResponse::mealCount).sum();
		double energy = 4 * carbs + 9 * fat + 4 * protein;
		int carbsPct = energy == 0 ? 0 : (int) Math.round(100 * 4 * carbs / energy);
		int fatPct = energy == 0 ? 0 : (int) Math.round(100 * 9 * fat / energy);
		int proteinPct = energy == 0 ? 0 : 100 - carbsPct - fatPct;
		return new MacroBreakdown(list.size(), meals, calories, NutritionCalculator.round1(carbs),
				NutritionCalculator.round1(fat), NutritionCalculator.round1(protein), carbsPct, fatPct, proteinPct);
	}

	@Tool(name = "getHighestAndLowestDays", description = """
			Retourne, parmi les 7 derniers jours où l'utilisateur a enregistré des repas, le jour le plus calorique et
			le moins calorique.""")
	public Extremes getHighestAndLowestDays() {
		LocalDate end = today();
		List<DailyStatsResponse> withMeals = stats.daily(end.minusDays(6), end)
			.stream()
			.filter(d -> d.mealCount() > 0)
			.toList();
		if (withMeals.isEmpty()) {
			return new Extremes(null, null);
		}
		DailyStatsResponse highest = withMeals.stream().max(java.util.Comparator.comparingInt(DailyStatsResponse::calories)).get();
		DailyStatsResponse lowest = withMeals.stream().min(java.util.Comparator.comparingInt(DailyStatsResponse::calories)).get();
		return new Extremes(highest, lowest);
	}

	@Tool(name = "setDailyGoal", description = """
			Définit ou modifie l'objectif calorique quotidien de l'utilisateur (entre 800 et 6000 kcal). À n'utiliser
			que si l'utilisateur demande explicitement de changer son objectif.""")
	public DailyGoal setDailyGoal(@ToolParam(description = "Nouvel objectif en kcal par jour") int dailyCalories) {
		if (dailyCalories < GOAL_MIN || dailyCalories > GOAL_MAX) {
			throw new IllegalArgumentException(
					"Objectif refusé : il doit être compris entre " + GOAL_MIN + " et " + GOAL_MAX + " kcal.");
		}
		return new DailyGoal(true, goals.setDailyCalories(dailyCalories));
	}

	@Tool(name = "getHydration", description = """
			Retourne le nombre de verres d'eau bus un jour donné et l'objectif quotidien (8 verres).""")
	public HydrationResponse getHydration(
			@ToolParam(description = "Jour au format AAAA-MM-JJ, par exemple 2026-12-09") String date) {
		LocalDate day = parse(date);
		return new HydrationResponse(day, hydration.glasses(day), HydrationService.GOAL_GLASSES);
	}

	@Tool(name = "getWeightHistory", description = """
			Retourne les pesées des N derniers jours (aujourd'hui compris), le dernier poids en kg et la variation
			entre la première et la dernière pesée. Sans pesée, le dernier poids est absent.""")
	public WeightSummary getWeightHistory(@ToolParam(description = "Nombre de jours, entre 1 et 365") int days) {
		return weightSummary(days);
	}

	@Tool(name = "getWeeklyChallenges", description = """
			Retourne les défis de la semaine en cours (lundi au dimanche) avec leur progression : régularité des
			repas, objectif calorique, hydratation, repas équilibrés, pesées.""")
	public WeeklyChallengesResponse getWeeklyChallenges() {
		return challenges.currentWeek();
	}

	private WeightSummary weightSummary(int days) {
		int n = Math.max(1, Math.min(days, 365));
		LocalDate end = today();
		List<WeightEntryResponse> entries = weights.between(end.minusDays(n - 1L), end)
			.stream()
			.map(e -> new WeightEntryResponse(e.getDay(), e.getWeightKg()))
			.toList();
		if (entries.isEmpty()) {
			return new WeightSummary(entries, null, null);
		}
		double latest = entries.getLast().weightKg();
		return new WeightSummary(entries, latest, NutritionCalculator.round1(latest - entries.getFirst().weightKg()));
	}

	private static CoachMeal toCoachMeal(MealSummaryView meal) {
		return new CoachMeal(meal.eatenAt().atZone(DateRange.ZONE).format(TIME), meal.dishName(), meal.calories(),
				meal.carbsG(), meal.fatG(), meal.proteinG(),
				MealBalance.of(meal.carbsG(), meal.fatG(), meal.proteinG()).score());
	}

	private static LocalDate parse(String date) {
		try {
			return LocalDate.parse(date.strip());
		}
		catch (DateTimeParseException e) {
			throw new IllegalArgumentException("Date invalide « " + date + " » : le format attendu est AAAA-MM-JJ.");
		}
	}
}
