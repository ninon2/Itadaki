package fr.epita.equipe.itadaki.exception;

/** Fichier absent, vide ou qui n'est pas une image JPEG, PNG ou WebP : 400. */
public class InvalidPhotoException extends RuntimeException {

	public InvalidPhotoException(String message) {
		super(message);
	}
}
