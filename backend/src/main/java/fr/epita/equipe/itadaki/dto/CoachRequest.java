package fr.epita.equipe.itadaki.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CoachRequest(
		@Schema(example = "Combien de calories me reste-t-il aujourd'hui ?") @NotBlank @Size(min = 3, max = 500) String question) {
}
