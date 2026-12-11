package fr.epita.equipe.itadaki.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CoachRequest(
		@Schema(example = "Combien de calories me reste-t-il aujourd'hui ?") @NotBlank @Size(min = 3, max = 500) String question,
		@Schema(description = "Derniers échanges (10 au plus), du plus ancien au plus récent. Facultatif.") @Size(max = 10) List<@Valid CoachTurn> history) {
}
