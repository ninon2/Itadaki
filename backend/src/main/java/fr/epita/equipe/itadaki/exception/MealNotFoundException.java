package fr.epita.equipe.itadaki.exception;

/** Repas inconnu : 404. */
public class MealNotFoundException extends RuntimeException {

	public MealNotFoundException(Long id) {
		super("Repas " + id + " introuvable");
	}
}
