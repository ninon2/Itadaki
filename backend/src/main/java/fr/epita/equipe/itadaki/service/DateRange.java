package fr.epita.equipe.itadaki.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

import fr.epita.equipe.itadaki.exception.InvalidRequestException;

// Intervalle de jours inclus, en heure de Paris, converti en [start, end[ en UTC pour la base
record DateRange(LocalDate from, LocalDate to) {

	static final ZoneId ZONE = ZoneId.of("Europe/Paris");

	// Bornes larges quand l'historique n'est pas filtre
	private static final LocalDate MIN = LocalDate.of(1970, 1, 1);
	private static final LocalDate MAX = LocalDate.of(9999, 12, 30);

	DateRange {
		if (from.isAfter(to)) {
			throw new InvalidRequestException("La date de début (" + from + ") est après la date de fin (" + to + ").");
		}
	}

	static DateRange optional(LocalDate from, LocalDate to) {
		return new DateRange(from != null ? from : MIN, to != null ? to : MAX);
	}

	static DateRange limited(LocalDate from, LocalDate to, int maxDays) {
		DateRange range = new DateRange(from, to);
		if (range.days() > maxDays) {
			throw new InvalidRequestException("Intervalle trop long : " + maxDays + " jours maximum.");
		}
		return range;
	}

	long days() {
		return ChronoUnit.DAYS.between(from, to) + 1;
	}

	Instant start() {
		return from.atStartOfDay(ZONE).toInstant();
	}

	Instant end() {
		return to.plusDays(1).atStartOfDay(ZONE).toInstant();
	}

	static LocalDate dayOf(Instant instant) {
		return LocalDate.ofInstant(instant, ZONE);
	}
}
