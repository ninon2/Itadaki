package fr.epita.equipe.itadaki.dto;

import java.time.LocalDate;

public record WeightEntryResponse(LocalDate date, double weightKg) {
}
