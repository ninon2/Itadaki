package fr.epita.equipe.itadaki.dto;

/** {@code dailyCalories} vaut null tant que l'utilisateur n'a pas défini d'objectif. */
public record GoalResponse(Integer dailyCalories) {
}
