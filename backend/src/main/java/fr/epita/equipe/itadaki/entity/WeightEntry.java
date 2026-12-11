package fr.epita.equipe.itadaki.entity;

import java.time.LocalDate;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

/** Pesée d'un jour (une seule par jour : une nouvelle saisie remplace la précédente). */
@Entity
public class WeightEntry {

	@Id
	private LocalDate day;

	private double weightKg;

	protected WeightEntry() {
	}

	public WeightEntry(LocalDate day, double weightKg) {
		this.day = day;
		this.weightKg = weightKg;
	}

	public LocalDate getDay() {
		return day;
	}

	public double getWeightKg() {
		return weightKg;
	}

	public void setWeightKg(double weightKg) {
		this.weightKg = weightKg;
	}
}
