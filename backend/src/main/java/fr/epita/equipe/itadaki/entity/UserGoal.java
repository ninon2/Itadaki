package fr.epita.equipe.itadaki.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

/** Objectif calorique quotidien. POC mono-utilisateur : une seule ligne, d'identifiant fixe. */
@Entity
public class UserGoal {

	public static final long SINGLETON_ID = 1L;

	@Id
	private Long id = SINGLETON_ID;

	private int dailyCalories;

	protected UserGoal() {
	}

	public UserGoal(int dailyCalories) {
		this.dailyCalories = dailyCalories;
	}

	public int getDailyCalories() {
		return dailyCalories;
	}

	public void setDailyCalories(int dailyCalories) {
		this.dailyCalories = dailyCalories;
	}
}
