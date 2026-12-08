package fr.epita.equipe.itadaki.storage;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Photos rangées dans un répertoire local, sous un nom aléatoire (UUID). */
@Component
public class FileSystemPhotoStorage implements PhotoStorage {

	private final Path root;

	public FileSystemPhotoStorage(@Value("${itadaki.storage.directory}") Path root) throws IOException {
		this.root = Files.createDirectories(root).toAbsolutePath().normalize();
	}

	@Override
	public String store(byte[] bytes, ImageType type) {
		String key = UUID.randomUUID() + "." + type.extension();
		try {
			Files.write(resolve(key), bytes);
		}
		catch (IOException e) {
			throw new UncheckedIOException("Impossible d'enregistrer la photo", e);
		}
		return key;
	}

	@Override
	public byte[] load(String key) {
		try {
			return Files.readAllBytes(resolve(key));
		}
		catch (IOException e) {
			throw new UncheckedIOException("Impossible de lire la photo " + key, e);
		}
	}

	@Override
	public void delete(String key) {
		try {
			Files.deleteIfExists(resolve(key));
		}
		catch (IOException e) {
			throw new UncheckedIOException("Impossible de supprimer la photo " + key, e);
		}
	}

	/** Empêche toute sortie du répertoire (« ../ ») même si une clé était corrompue. */
	private Path resolve(String key) {
		Path path = root.resolve(key).normalize();
		if (!path.getParent().equals(root)) {
			throw new IllegalArgumentException("Clé de photo invalide : " + key);
		}
		return path;
	}
}
