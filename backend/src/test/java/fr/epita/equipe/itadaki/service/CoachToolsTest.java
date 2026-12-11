package fr.epita.equipe.itadaki.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import fr.epita.equipe.itadaki.dto.ChallengeResponse;
import fr.epita.equipe.itadaki.dto.DailyStatsResponse;
import fr.epita.equipe.itadaki.dto.HydrationResponse;
import fr.epita.equipe.itadaki.dto.WeeklyChallengesResponse;
import fr.epita.equipe.itadaki.entity.WeightEntry;
import fr.epita.equipe.itadaki.repository.MealSummaryView;

class CoachToolsTest {

	private final StatsService stats = mock(StatsService.class);
	private final GoalService goals = mock(GoalService.class);
	private final HydrationService hydration = mock(HydrationService.class);
	private final WeightService weights = mock(WeightService.class);
	private final ChallengeService challenges = mock(ChallengeService.class);
	private final CoachTools tools = new CoachTools(stats, goals, hydration, weights, challenges);

	private void stubWellbeing(LocalDate today) {
		given(hydration.glasses(today)).willReturn(5);
		given(weights.between(today.minusDays(29), today)).willReturn(List.of());
		given(challenges.currentWeek()).willReturn(new WeeklyChallengesResponse(today, today.plusDays(6),
				List.of(new ChallengeResponse("water", "Hydratation", "Boire 8 verres", 3, 5, false))));
	}

	@Test
	void dailyTotalsReadsTheRequestedDay() {
		LocalDate day = LocalDate.of(2026, 12, 9);
		DailyStatsResponse totals = new DailyStatsResponse(day, 2, 1125, 178, 44.5, 72);
		given(stats.daily(day, day)).willReturn(List.of(totals));

		assertThat(tools.getDailyTotals(" 2026-12-09 ")).isEqualTo(totals);
	}

	@Test
	void dailyTotalsExplainsAnInvalidDateSoTheModelCanRetry() {
		assertThatThrownBy(() -> tools.getDailyTotals("demain")).isInstanceOf(IllegalArgumentException.class)
			.hasMessageContaining("AAAA-MM-JJ");
	}

	@Test
	void weekSummaryCoversTheLastSevenDaysWithTotalAndAverage() {
		LocalDate today = tools.today();
		List<DailyStatsResponse> week = new ArrayList<>();
		for (int i = 6; i >= 0; i--) {
			week.add(new DailyStatsResponse(today.minusDays(i), 1, 2000 + i, 0, 0, 0));
		}
		given(stats.daily(today.minusDays(6), today)).willReturn(week);

		CoachTools.WeekSummary summary = tools.getWeekSummary();

		assertThat(summary.days()).hasSize(7);
		assertThat(summary.totalCalories()).isEqualTo(14021);
		assertThat(summary.averageCaloriesPerDay()).isEqualTo(2003);
	}

	@Test
	void goalToolDistinguishesDefinedFromMissing() {
		given(goals.dailyCalories()).willReturn(Optional.of(1900), Optional.empty());

		assertThat(tools.getDailyGoal()).isEqualTo(new CoachTools.DailyGoal(true, 1900));
		assertThat(tools.getDailyGoal()).isEqualTo(new CoachTools.DailyGoal(false, null));
	}

	@Test
	void mealsOfDayListsDishesWithTheParisTime() {
		LocalDate day = LocalDate.of(2026, 12, 9);
		// 12:30 UTC = 13:30 a Paris en hiver
		given(stats.mealsOfDay(day)).willReturn(
				List.of(new MealSummaryView(1L, Instant.parse("2026-12-09T12:30:00Z"), "Salade César", 400, 20, 25, 30, 1)));

		assertThat(tools.getMealsOfDay("2026-12-09"))
			.containsExactly(new CoachTools.CoachMeal("13:30", "Salade César", 400, 20, 25, 30, 0));
	}

	@Test
	void macroBreakdownGivesGramsAndShareOfCalories() {
		LocalDate today = tools.today();
		// 100 g glucides (400 kcal), 50 g lipides (450 kcal), 50 g proteines (200 kcal) = 1050 kcal
		given(stats.daily(today.minusDays(1), today)).willReturn(List.of(
				new DailyStatsResponse(today.minusDays(1), 1, 500, 50, 25, 25),
				new DailyStatsResponse(today, 1, 550, 50, 25, 25)));

		CoachTools.MacroBreakdown result = tools.getMacroBreakdown(2);

		assertThat(result.days()).isEqualTo(2);
		assertThat(result.mealCount()).isEqualTo(2);
		assertThat(result.totalCalories()).isEqualTo(1050);
		assertThat(result.carbsPercent()).isEqualTo(38);
		assertThat(result.fatPercent()).isEqualTo(43);
		assertThat(result.proteinPercent()).isEqualTo(19);
	}

	@Test
	void macroBreakdownWithoutMealsIsAllZero() {
		LocalDate today = tools.today();
		given(stats.daily(today.minusDays(6), today)).willReturn(List.of(new DailyStatsResponse(today, 0, 0, 0, 0, 0)));

		CoachTools.MacroBreakdown result = tools.getMacroBreakdown(7);

		assertThat(result.carbsPercent() + result.fatPercent() + result.proteinPercent()).isZero();
	}

	@Test
	void highestAndLowestDaysIgnoreDaysWithoutMeals() {
		LocalDate today = tools.today();
		DailyStatsResponse low = new DailyStatsResponse(today.minusDays(3), 1, 300, 0, 0, 0);
		DailyStatsResponse high = new DailyStatsResponse(today.minusDays(1), 2, 2400, 0, 0, 0);
		given(stats.daily(today.minusDays(6), today)).willReturn(List.of(
				new DailyStatsResponse(today.minusDays(6), 0, 0, 0, 0, 0), low, high,
				new DailyStatsResponse(today, 0, 0, 0, 0, 0)));

		CoachTools.Extremes result = tools.getHighestAndLowestDays();

		assertThat(result.highest()).isEqualTo(high);
		assertThat(result.lowest()).isEqualTo(low);
	}

	@Test
	void highestAndLowestDaysAreNullWithoutAnyMeal() {
		LocalDate today = tools.today();
		given(stats.daily(today.minusDays(6), today)).willReturn(List.of(new DailyStatsResponse(today, 0, 0, 0, 0, 0)));

		assertThat(tools.getHighestAndLowestDays()).isEqualTo(new CoachTools.Extremes(null, null));
	}

	@Test
	void setDailyGoalSavesAValidGoalAndRefusesOutOfRangeOnes() {
		given(goals.setDailyCalories(1800)).willReturn(1800);

		assertThat(tools.setDailyGoal(1800)).isEqualTo(new CoachTools.DailyGoal(true, 1800));
		assertThatThrownBy(() -> tools.setDailyGoal(100)).isInstanceOf(IllegalArgumentException.class);
		assertThatThrownBy(() -> tools.setDailyGoal(9000)).isInstanceOf(IllegalArgumentException.class);
		org.mockito.Mockito.verify(goals, org.mockito.Mockito.never()).setDailyCalories(100);
	}

	@Test
	void contextSummaryContainsTheRealGoalMealsAndWeek() {
		LocalDate today = tools.today();
		stubWellbeing(today);
		given(goals.dailyCalories()).willReturn(Optional.of(1500));
		given(stats.mealsOfDay(today)).willReturn(
				List.of(new MealSummaryView(1L, Instant.parse("2026-12-09T12:30:00Z"), "Salade César", 400, 20, 25, 30, 1)));
		given(stats.daily(today.minusDays(6), today)).willReturn(List.of(
				new DailyStatsResponse(today.minusDays(1), 1, 794, 10, 20, 30),
				new DailyStatsResponse(today, 3, 2514, 40, 50, 60)));

		String context = tools.contextSummary();

		assertThat(context).contains("Objectif quotidien : 1500 kcal", "13:30 Salade César : 400 kcal",
				today.minusDays(1) + " : 1 repas, 794 kcal", "Total sur 7 jours : 3308 kcal", "Jours avec repas : 2",
				"Moyenne par jour avec repas : 1654 kcal", "objectif dépassé de 1014 kcal",
				"Répartition des calories sur 7 jours", "Eau aujourd'hui : 5 verres sur 8",
				"Poids : aucune pesée enregistrée", "Hydratation : 3/5");
	}

	@Test
	void contextSummaryHandlesNoGoalAndNoMeal() {
		LocalDate today = tools.today();
		stubWellbeing(today);
		given(goals.dailyCalories()).willReturn(Optional.empty());
		given(stats.mealsOfDay(today)).willReturn(List.of());
		given(stats.daily(today.minusDays(6), today)).willReturn(List.of(new DailyStatsResponse(today, 0, 0, 0, 0, 0)));

		assertThat(tools.contextSummary()).contains("Objectif quotidien : non défini", "aucun repas enregistré",
				"Jours avec repas : 0").doesNotContain("Moyenne par jour");
	}

	@Test
	void hydrationToolReadsTheGlassesOfTheDay() {
		LocalDate day = LocalDate.of(2026, 12, 9);
		given(hydration.glasses(day)).willReturn(6);

		assertThat(tools.getHydration("2026-12-09")).isEqualTo(new HydrationResponse(day, 6, 8));
	}

	@Test
	void weightHistoryGivesLatestWeightAndChange() {
		LocalDate today = tools.today();
		given(weights.between(today.minusDays(29), today)).willReturn(
				List.of(new WeightEntry(today.minusDays(20), 70.0), new WeightEntry(today, 68.6)));

		CoachTools.WeightSummary summary = tools.getWeightHistory(30);

		assertThat(summary.latestKg()).isEqualTo(68.6);
		assertThat(summary.changeKg()).isEqualTo(-1.4);
		assertThat(summary.entries()).hasSize(2);
	}

	@Test
	void weightHistoryWithoutEntriesHasNoLatestWeight() {
		LocalDate today = tools.today();
		given(weights.between(today.minusDays(6), today)).willReturn(List.of());

		assertThat(tools.getWeightHistory(7).latestKg()).isNull();
	}

	@Test
	void weeklyChallengesToolReturnsTheServiceResult() {
		LocalDate today = tools.today();
		stubWellbeing(today);

		assertThat(tools.getWeeklyChallenges().challenges()).hasSize(1);
	}
}
