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

import fr.epita.equipe.itadaki.dto.DailyStatsResponse;

class CoachToolsTest {

	private final StatsService stats = mock(StatsService.class);
	private final GoalService goals = mock(GoalService.class);
	private final CoachTools tools = new CoachTools(stats, goals);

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
}
