package fr.epita.equipe.itadaki.entity;

import java.time.LocalDate;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

/** Verres d'eau bus un jour donné (jour en heure de Paris). Une ligne par jour. */
@Entity
public class HydrationLog {

	@Id
	private LocalDate day;

	private int glasses;

	protected HydrationLog() {
	}

	public HydrationLog(LocalDate day, int glasses) {
		this.day = day;
		this.glasses = glasses;
	}

	public LocalDate getDay() {
		return day;
	}

	public int getGlasses() {
		return glasses;
	}

	public void setGlasses(int glasses) {
		this.glasses = glasses;
	}
}
