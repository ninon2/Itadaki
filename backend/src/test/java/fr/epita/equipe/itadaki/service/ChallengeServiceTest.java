package fr.epita.equipe.itadaki.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import fr.epita.equipe.itadaki.dto.ChallengeResponse;
import fr.epita.equipe.itadaki.dto.DailyStatsResponse;
import fr.epita.equipe.itadaki.entity.HydrationLog;
import fr.epita.equipe.itadaki.entity.WeightEntry;
import fr.epita.equipe.itadaki.repository.MealSummaryView;

class ChallengeServiceTest {

	private final StatsService stats = mock(StatsService.class);
	private final GoalService goals = mock(GoalService.class);
	private final HydrationService hydration = mock(HydrationService.class);
	private final WeightService weights = mock(WeightService.class);
	private final ChallengeService service = new ChallengeService(stats, goals, hydration, weights);

	private final LocalDate monday = HydrationService.today().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));

	private ChallengeResponse find(String id) {
		return service.currentWeek().challenges().stream().filter(c -> c.id().equals(id)).findFirst().orElseThrow();
	}

	private List<DailyStatsResponse> week(int... calories) {
		List<DailyStatsResponse> days = new ArrayList<>();
		for (int i = 0; i < 7; i++) {
			int kcal = i < calories.length ? calories[i] : 0;
			days.add(new DailyStatsResponse(monday.plusDays(i), kcal > 0 ? 1 : 0, kcal, 0, 0, 0));
		}
		return days;
	}

	@Test
	void theWeekRunsFromMondayToSunday() {
		given(stats.daily(monday, monday.plusDays(6))).willReturn(week());
		given(goals.dailyCalories()).willReturn(Optional.empty());

		var response = service.currentWeek();

		assertThat(response.weekStart()).isEqualTo(monday);
		assertThat(response.weekEnd()).isEqualTo(monday.plusDays(6));
		assertThat(response.challenges()).hasSize(5);
	}

	@Test
	void loggingAndGoalChallengesCountTheDaysThatQualify() {
		given(stats.daily(monday, monday.plusDays(6))).willReturn(week(1400, 1600, 1500, 2000, 1000));
		given(goals.dailyCalories()).willReturn(Optional.of(1500));

		assertThat(find("logging").current()).isEqualTo(5);
		assertThat(find("logging").completed()).isTrue();
		// 1400, 1500 et 1000 sont sous l'objectif de 1500 : 3 jours sur 4
		assertThat(find("goal").current()).isEqualTo(3);
		assertThat(find("goal").completed()).isFalse();
	}

	@Test
	void goalChallengeIsInactiveWithoutAGoal() {
		given(stats.daily(monday, monday.plusDays(6))).willReturn(week(1400, 1600));
		given(goals.dailyCalories()).willReturn(Optional.empty());

		assertThat(find("goal").current()).isZero();
		assertThat(find("goal").description()).contains("Définissez un objectif");
	}

	@Test
	void waterBalanceAndWeightChallengesUseTheirOwnData() {
		given(stats.daily(monday, monday.plusDays(6))).willReturn(week());
		given(goals.dailyCalories()).willReturn(Optional.empty());
		given(hydration.between(monday, monday.plusDays(6))).willReturn(List.of(new HydrationLog(monday, 8),
				new HydrationLog(monday.plusDays(1), 9), new HydrationLog(monday.plusDays(2), 3)));
		// repas equilibre (40/36/24 %) et repas tres desequilibre (lipides seuls)
		given(stats.meals(monday, monday.plusDays(6))).willReturn(List.of(
				new MealSummaryView(1L, Instant.now(), "Bowl", 500, 50, 20, 30, 1),
				new MealSummaryView(2L, Instant.now(), "Beurre", 450, 0, 50, 0, 1)));
		given(weights.between(monday, monday.plusDays(6))).willReturn(
				List.of(new WeightEntry(monday, 70), new WeightEntry(monday.plusDays(3), 69.5)));

		assertThat(find("water").current()).isEqualTo(2);
		assertThat(find("balance").current()).isEqualTo(1);
		assertThat(find("weight").current()).isEqualTo(2);
		assertThat(find("weight").completed()).isTrue();
	}

	@Test
	void progressIsCappedAtTheTarget() {
		given(stats.daily(any(), any())).willReturn(week(1000, 1000, 1000, 1000, 1000, 1000, 1000));
		given(goals.dailyCalories()).willReturn(Optional.of(1500));

		assertThat(find("logging").current()).isEqualTo(5);
		assertThat(find("logging").target()).isEqualTo(5);
	}
}
