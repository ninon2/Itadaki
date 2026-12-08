package fr.epita.equipe.itadaki.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * Ingrédient d'une analyse. Les macros par ingrédient sont nulles pour une correction manuelle
 * (l'utilisateur ne saisit que les totaux).
 */
@Embeddable
public class Ingredient {

	@Column(nullable = false)
	private String name;

	private Double quantityG;
	private Double carbsG;
	private Double fatG;
	private Double proteinG;

	protected Ingredient() {
	}

	public Ingredient(String name, Double quantityG, Double carbsG, Double fatG, Double proteinG) {
		this.name = name;
		this.quantityG = quantityG;
		this.carbsG = carbsG;
		this.fatG = fatG;
		this.proteinG = proteinG;
	}

	public String getName() {
		return name;
	}

	public Double getQuantityG() {
		return quantityG;
	}

	public Double getCarbsG() {
		return carbsG;
	}

	public Double getFatG() {
		return fatG;
	}

	public Double getProteinG() {
		return proteinG;
	}
}
