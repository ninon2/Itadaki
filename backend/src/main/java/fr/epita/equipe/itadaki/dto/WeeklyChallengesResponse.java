package fr.epita.equipe.itadaki.dto;

import java.time.LocalDate;
import java.util.List;

/** Défis de la semaine en cours (du lundi au dimanche, heure de Paris). */
public record WeeklyChallengesResponse(LocalDate weekStart, LocalDate weekEnd, List<ChallengeResponse> challenges) {
}
