package fr.epita.equipe.itadaki.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReanalyzeRequest(@NotBlank @Size(min = 3, max = 500) String feedback) {
}
