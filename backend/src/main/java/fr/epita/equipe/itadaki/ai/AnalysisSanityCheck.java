package fr.epita.equipe.itadaki.ai;

/**
 * Secruite sur la réponse du modèle : une réponse incohérente est traitée comme une erreur, ce qui
 * déclenche un nouvel essai.
 */
final class AnalysisSanityCheck {

	/** Masse maximale plausible d'un ingrédient dans une assiette. */
	static final double MAX_INGREDIENT_G = 1500;
	/** Une assiette au-delà est presque certainement une erreur d'estimation. */
	static final double MAX_DISH_KCAL = 3000;

	private AnalysisSanityCheck() {
	}

	static void verify(AiDishAnalysis a) {
		if (a == null) {
			throw new InvalidAiResponseException("réponse vide");
		}
		if (a.confidence() < 0 || a.confidence() > 1) {
			throw new InvalidAiResponseException("confiance hors de [0, 1] : " + a.confidence());
		}
		if (!a.food()) {
			return;
		}
		if (a.dishName() == null || a.dishName().isBlank()) {
			throw new InvalidAiResponseException("nom du plat absent");
		}
		if (a.ingredients() == null || a.ingredients().isEmpty()) {
			throw new InvalidAiResponseException("aucun ingrédient");
		}
		double kcal = 0;
		for (AiIngredient i : a.ingredients()) {
			if (i.name() == null || i.name().isBlank()) {
				throw new InvalidAiResponseException("ingrédient sans nom");
			}
			if (i.quantityG() <= 0 || i.quantityG() > MAX_INGREDIENT_G) {
				throw new InvalidAiResponseException("masse invalide pour " + i.name() + " : " + i.quantityG());
			}
			if (i.carbsG() < 0 || i.fatG() < 0 || i.proteinG() < 0) {
				throw new InvalidAiResponseException("macro négative pour " + i.name());
			}
			// Les macros ne peuvent pas peser plus que l'aliment lui-même.
			if (i.carbsG() + i.fatG() + i.proteinG() > i.quantityG() * 1.01) {
				throw new InvalidAiResponseException("macros supérieures à la masse pour " + i.name());
			}
			kcal += 4 * i.carbsG() + 4 * i.proteinG() + 9 * i.fatG();
		}
		if (kcal > MAX_DISH_KCAL) {
			throw new InvalidAiResponseException("total improbable : " + Math.round(kcal) + " kcal");
		}
	}

	static final class InvalidAiResponseException extends RuntimeException {

		InvalidAiResponseException(String message) {
			super("Réponse de l'IA incohérente : " + message);
		}
	}
}
