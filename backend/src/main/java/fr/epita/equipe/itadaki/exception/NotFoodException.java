package fr.epita.equipe.itadaki.exception;

/** L'IA estime que la photo ne montre pas de nourriture : 422. */
public class NotFoodException extends RuntimeException {

	public NotFoodException(String reason) {
		super(reason == null || reason.isBlank()
				? "La photo ne semble pas montrer de nourriture."
				: "La photo ne semble pas montrer de nourriture : " + reason);
	}
}
