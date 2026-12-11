package fr.epita.equipe.itadaki.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import fr.epita.equipe.itadaki.entity.HydrationLog;
import fr.epita.equipe.itadaki.exception.InvalidRequestException;
import fr.epita.equipe.itadaki.repository.HydrationRepository;

/** Suivi de l'hydratation : nombre de verres d'eau par jour. */
@Service
public class HydrationService {

	public static final int GOAL_GLASSES = 8;

	private final HydrationRepository repository;

	public HydrationService(HydrationRepository repository) {
		this.repository = repository;
	}

	public static LocalDate today() {
		return LocalDate.now(DateRange.ZONE);
	}

	@Transactional(readOnly = true)
	public int glasses(LocalDate day) {
		return repository.findById(day).map(HydrationLog::getGlasses).orElse(0);
	}

	@Transactional
	public int setGlasses(LocalDate day, int glasses) {
		if (day.isAfter(today())) {
			throw new InvalidRequestException("La date " + day + " est dans le futur.");
		}
		HydrationLog log = repository.findById(day).orElseGet(() -> new HydrationLog(day, glasses));
		log.setGlasses(glasses);
		return repository.save(log).getGlasses();
	}

	@Transactional(readOnly = true)
	public List<HydrationLog> between(LocalDate from, LocalDate to) {
		return repository.findByDayBetween(from, to);
	}
}
