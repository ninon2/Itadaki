package fr.epita.equipe.itadaki.ai;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;

class AnalysisSanityCheckTest {

	private static AiDishAnalysis dish(AiIngredient... ingredients) {
		return new AiDishAnalysis(true, "Plat", List.of(ingredients), 0.8, "ok");
	}

	@Test
	void acceptsPlausibleDish() {
		assertThatCode(() -> AnalysisSanityCheck.verify(dish(new AiIngredient("riz", 180, 50, 0.5, 5))))
			.doesNotThrowAnyException();
	}

	@Test
	void acceptsNotFoodWithoutIngredients() {
		assertThatCode(() -> AnalysisSanityCheck.verify(new AiDishAnalysis(false, "", List.of(), 0.9, "Un chat")))
			.doesNotThrowAnyException();
	}

	@Test
	void rejectsMacrosHeavierThanTheFood() {
		// Erreur réelle du modèle : valeurs pour 100 g appliquées à une portion de 30 g.
		assertThatThrownBy(() -> AnalysisSanityCheck.verify(dish(new AiIngredient("noix", 30, 14, 60, 20))))
			.hasMessageContaining("macros supérieures à la masse");
	}

	@Test
	void rejectsNegativeOrEmpty() {
		assertThatThrownBy(() -> AnalysisSanityCheck.verify(dish(new AiIngredient("riz", 100, -1, 0, 0))))
			.hasMessageContaining("négative");
		assertThatThrownBy(() -> AnalysisSanityCheck.verify(dish())).hasMessageContaining("aucun ingrédient");
	}

	@Test
	void rejectsImplausibleTotal() {
		assertThatThrownBy(() -> AnalysisSanityCheck.verify(dish(new AiIngredient("huile", 400, 0, 399, 0))))
			.hasMessageContaining("total improbable");
	}
}
