package fr.epita.equipe.itadaki.service;

import java.util.List;

import fr.epita.equipe.itadaki.entity.Ingredient;
import fr.epita.equipe.itadaki.entity.NutritionTotals;

/**
 * Seul endroit où l'on calcule les totaux d'un plat. On n'utilise jamais le total donné par l'IA :
 * on additionne ses ingrédients, ce qui garantit des chiffres cohérents avec le détail.
 */
public final class NutritionCalculator {

	public static final int KCAL_PER_G_CARBS = 4;
	public static final int KCAL_PER_G_PROTEIN = 4;
	public static final int KCAL_PER_G_FAT = 9;

	private NutritionCalculator() {
	}

	/** Totaux à partir des macros de chaque ingrédient (les valeurs nulles comptent pour 0). */
	public static NutritionTotals sum(List<Ingredient> ingredients) {
		double carbs = 0;
		double fat = 0;
		double protein = 0;
		for (Ingredient i : ingredients) {
			carbs += orZero(i.getCarbsG());
			fat += orZero(i.getFatG());
			protein += orZero(i.getProteinG());
		}
		return fromMacros(carbs, fat, protein);
	}

	/** Totaux à partir de macros déjà connues (correction manuelle). */
	public static NutritionTotals fromMacros(double carbsG, double fatG, double proteinG) {
		double carbs = round1(carbsG);
		double fat = round1(fatG);
		double protein = round1(proteinG);
		int kcal = (int) Math.round(KCAL_PER_G_CARBS * carbs + KCAL_PER_G_PROTEIN * protein + KCAL_PER_G_FAT * fat);
		return new NutritionTotals(carbs, fat, protein, kcal);
	}

	static double round1(double value) {
		return Math.round(value * 10) / 10.0;
	}

	private static double orZero(Double value) {
		return value == null ? 0 : value;
	}
}
