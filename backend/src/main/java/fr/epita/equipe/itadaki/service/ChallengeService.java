package fr.epita.equipe.itadaki.service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import fr.epita.equipe.itadaki.dto.ChallengeResponse;
import fr.epita.equipe.itadaki.dto.DailyStatsResponse;
import fr.epita.equipe.itadaki.dto.WeeklyChallengesResponse;
import fr.epita.equipe.itadaki.entity.HydrationLog;
import fr.epita.equipe.itadaki.repository.MealSummaryView;

/** Défis de la semaine en cours : calculés à la demande à partir des données existantes, rien n'est stocké. */
@Service
public class ChallengeService {

	static final int GOOD_BALANCE = 7;

	private final StatsService stats;
	private final GoalService goals;
	private final HydrationService hydration;
	private final WeightService weights;

	public ChallengeService(StatsService stats, GoalService goals, HydrationService hydration, WeightService weights) {
		this.stats = stats;
		this.goals = goals;
		this.hydration = hydration;
		this.weights = weights;
	}

	public WeeklyChallengesResponse currentWeek() {
		LocalDate today = HydrationService.today();
		LocalDate start = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
		LocalDate end = start.plusDays(6);

		List<DailyStatsResponse> days = stats.daily(start, end);
		long loggedDays = days.stream().filter(d -> d.mealCount() > 0).count();

		Integer goal = goals.dailyCalories().orElse(null);
		long underGoalDays = goal == null ? 0
				: days.stream().filter(d -> d.mealCount() > 0 && d.calories() <= goal).count();

		Set<LocalDate> hydratedDays = hydration.between(start, end)
			.stream()
			.filter(h -> h.getGlasses() >= HydrationService.GOAL_GLASSES)
			.map(HydrationLog::getDay)
			.collect(Collectors.toSet());

		long balancedMeals = stats.meals(start, end)
			.stream()
			.filter(m -> MealBalance.of(m.carbsG(), m.fatG(), m.proteinG()).score() >= GOOD_BALANCE)
			.count();

		int weighIns = weights.between(start, end).size();

		List<ChallengeResponse> list = List.of(
				challenge("logging", "Régularité", "Enregistrer vos repas 5 jours cette semaine", (int) loggedDays, 5),
				challenge("goal", "Sous l'objectif",
						goal == null ? "Définissez un objectif calorique pour activer ce défi"
								: "Rester sous " + goal + " kcal pendant 4 jours",
						(int) underGoalDays, 4),
				challenge("water", "Hydratation", "Boire " + HydrationService.GOAL_GLASSES + " verres d'eau pendant 5 jours",
						hydratedDays.size(), 5),
				challenge("balance", "Assiettes équilibrées", "Faire 5 repas avec un score d'équilibre d'au moins " + GOOD_BALANCE,
						(int) balancedMeals, 5),
				challenge("weight", "Suivi du poids", "Vous peser 2 fois cette semaine", weighIns, 2));
		return new WeeklyChallengesResponse(start, end, list);
	}

	private static ChallengeResponse challenge(String id, String title, String description, int current, int target) {
		int shown = Math.min(current, target);
		return new ChallengeResponse(id, title, description, shown, target, current >= target);
	}
}
