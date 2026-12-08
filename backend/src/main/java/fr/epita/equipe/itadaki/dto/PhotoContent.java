package fr.epita.equipe.itadaki.dto;

/** Octets d'une photo et son type MIME, pour la servir telle quelle. */
public record PhotoContent(byte[] bytes, String contentType) {
}
