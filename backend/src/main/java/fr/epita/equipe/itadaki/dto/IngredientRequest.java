package fr.epita.equipe.itadaki.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record IngredientRequest(@NotBlank @Size(max = 255) String name, @PositiveOrZero Double quantityG) {
}
