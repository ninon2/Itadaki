package fr.epita.equipe.itadaki.exception;

/** L'IA ne répond pas ou répond un contenu inexploitable : 502. */
public class AiUnavailableException extends RuntimeException {

	public AiUnavailableException(String message, Throwable cause) {
		super(message, cause);
	}
}
