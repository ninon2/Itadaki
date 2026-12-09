package fr.epita.equipe.itadaki.exception;

// Parametres coherents un par un mais pas ensemble (ex. from apres to) : 400
public class InvalidRequestException extends RuntimeException {

	public InvalidRequestException(String message) {
		super(message);
	}
}
