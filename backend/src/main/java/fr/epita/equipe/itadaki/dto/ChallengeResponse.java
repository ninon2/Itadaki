package fr.epita.equipe.itadaki.dto;

/** Un défi de la semaine : {@code current} sur {@code target}. */
public record ChallengeResponse(String id, String title, String description, int current, int target,
		boolean completed) {
}
