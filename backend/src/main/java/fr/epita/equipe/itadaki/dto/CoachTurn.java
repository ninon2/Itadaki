package fr.epita.equipe.itadaki.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Un message déjà échangé avec le coach, renvoyé par le front pour donner du contexte (le back ne stocke rien). */
public record CoachTurn(
		@Schema(allowableValues = { "user", "assistant" }) @Pattern(regexp = "user|assistant") String role,
		@NotBlank @Size(max = 1000) String content) {
}
