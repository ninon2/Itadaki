package fr.epita.equipe.itadaki.dto;

import java.time.LocalDate;

public record HydrationResponse(LocalDate date, int glasses, int goalGlasses) {
}
