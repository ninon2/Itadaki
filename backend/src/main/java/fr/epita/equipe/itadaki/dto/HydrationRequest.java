package fr.epita.equipe.itadaki.dto;

import java.time.LocalDate;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record HydrationRequest(
		@Schema(description = "Jour (AAAA-MM-JJ), aujourd'hui par défaut", example = "2026-12-11") LocalDate date,
		@Schema(example = "5") @NotNull @Min(0) @Max(30) Integer glasses) {
}
