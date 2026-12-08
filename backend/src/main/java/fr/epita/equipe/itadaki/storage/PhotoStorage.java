package fr.epita.equipe.itadaki.storage;

/**
 * Stockage des photos.
 */
public interface PhotoStorage {

	/** Enregistre la photo et renvoie la clé qui permet de la relire. */
	String store(byte[] bytes, ImageType type);

	byte[] load(String key);

	void delete(String key);
}
