package fr.epita.equipe.itadaki.dto;

import java.time.LocalDate;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

public record WeightRequest(
		@Schema(description = "Jour (AAAA-MM-JJ), aujourd'hui par défaut", example = "2026-12-11") LocalDate date,
		@Schema(example = "68.4") @NotNull @DecimalMin("20.0") @DecimalMax("400.0") Double weightKg) {
}
