package fr.epita.equipe.itadaki.service;

/**
 * Score d'équilibre d'un repas, de 0 à 10, calculé à partir de la part des calories apportée par chaque macro.
 * Plages de référence (en % des calories) : glucides 40-60, lipides 20-35, protéines 15-35. Chaque point de
 * pourcentage hors plage retire 0,25 point. Ce n'est pas un avis médical : le sucre, les fibres et les vitamines
 * ne sont pas connus.
 */
public final class MealBalance {

	public record Balance(int score, String label) {
	}

	private static final double PENALTY_PER_POINT = 0.25;

	private MealBalance() {
	}

	public static Balance of(double carbsG, double fatG, double proteinG) {
		double energy = 4 * carbsG + 9 * fatG + 4 * proteinG;
		if (energy <= 0) {
			return new Balance(0, "Pas de données");
		}
		double distance = outside(100 * 4 * carbsG / energy, 40, 60) + outside(100 * 9 * fatG / energy, 20, 35)
				+ outside(100 * 4 * proteinG / energy, 15, 35);
		int score = (int) Math.max(0, Math.round(10 - PENALTY_PER_POINT * distance));
		return new Balance(score, label(score));
	}

	static String label(int score) {
		if (score >= 8) {
			return "Très équilibré";
		}
		if (score >= 6) {
			return "Plutôt équilibré";
		}
		if (score >= 4) {
			return "À rééquilibrer";
		}
		return "Déséquilibré";
	}

	private static double outside(double value, double min, double max) {
		if (value < min) {
			return min - value;
		}
		return value > max ? value - max : 0;
	}
}
