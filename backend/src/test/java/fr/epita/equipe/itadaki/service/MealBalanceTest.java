package fr.epita.equipe.itadaki.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class MealBalanceTest {

	@Test
	void aBalancedMealScoresHigh() {
		// 50 g glucides (200 kcal), 20 g lipides (180), 30 g proteines (120) : 40 % / 36 % / 24 %
		MealBalance.Balance balance = MealBalance.of(50, 20, 30);

		assertThat(balance.score()).isGreaterThanOrEqualTo(8);
		assertThat(balance.label()).isEqualTo("Très équilibré");
	}

	@Test
	void aPureFatMealScoresLow() {
		MealBalance.Balance balance = MealBalance.of(0, 50, 0);

		assertThat(balance.score()).isLessThanOrEqualTo(3);
		assertThat(balance.label()).isEqualTo("Déséquilibré");
	}

	@Test
	void aMealWithoutEnergyHasNoScore() {
		assertThat(MealBalance.of(0, 0, 0)).isEqualTo(new MealBalance.Balance(0, "Pas de données"));
	}

	@Test
	void scoreStaysBetweenZeroAndTen() {
		for (double carbs : new double[] { 0, 10, 100, 500 }) {
			for (double fat : new double[] { 0, 10, 100 }) {
				int score = MealBalance.of(carbs, fat, 5).score();
				assertThat(score).isBetween(0, 10);
			}
		}
	}
}
