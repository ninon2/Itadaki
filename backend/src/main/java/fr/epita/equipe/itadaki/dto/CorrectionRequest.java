package fr.epita.equipe.itadaki.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record CorrectionRequest(
		@NotBlank @Size(max = 255) String dishName,
		@Valid List<IngredientRequest> ingredients,
		@NotNull @PositiveOrZero @Max(2000) Double carbsG,
		@NotNull @PositiveOrZero @Max(2000) Double fatG,
		@NotNull @PositiveOrZero @Max(2000) Double proteinG) {
}
