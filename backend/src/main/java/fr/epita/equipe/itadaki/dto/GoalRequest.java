package fr.epita.equipe.itadaki.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record GoalRequest(
		@Schema(example = "1900") @NotNull @Min(800) @Max(6000) Integer dailyCalories) {
}
