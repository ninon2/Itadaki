package fr.epita.equipe.itadaki.ai;

/** Photo envoyée à l'IA : octets et type MIME (déjà vérifié). */
public record DishPhoto(byte[] bytes, String contentType) {
}
