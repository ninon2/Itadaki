package fr.epita.equipe.itadaki.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import fr.epita.equipe.itadaki.entity.Ingredient;
import fr.epita.equipe.itadaki.entity.NutritionTotals;

class NutritionCalculatorTest {

	@Test
	void caloriesFollowAtwaterFactors() {
		// 4 × 50 + 4 × 30 + 9 × 10 = 410
		assertThat(NutritionCalculator.fromMacros(50, 10, 30)).isEqualTo(new NutritionTotals(50, 10, 30, 410));
	}

	@Test
	void totalsAreTheSumOfIngredients() {
		List<Ingredient> ingredients = List.of(new Ingredient("riz blanc cuit", 180.0, 50.4, 0.5, 4.9),
				new Ingredient("poulet", 150.0, 0.0, 5.4, 46.5), new Ingredient("sel", null, null, null, null));

		NutritionTotals totals = NutritionCalculator.sum(ingredients);

		assertThat(totals.carbsG()).isEqualTo(50.4);
		assertThat(totals.fatG()).isEqualTo(5.9);
		assertThat(totals.proteinG()).isEqualTo(51.4);
		assertThat(totals.calories()).isEqualTo(460); // 4 × 50.4 + 4 × 51.4 + 9 × 5.9 = 460.3
	}

	@Test
	void macrosAreRoundedToOneDecimal() {
		assertThat(NutritionCalculator.fromMacros(10.04, 3.06, 7.15)).isEqualTo(new NutritionTotals(10.0, 3.1, 7.2, 97));
	}
}
