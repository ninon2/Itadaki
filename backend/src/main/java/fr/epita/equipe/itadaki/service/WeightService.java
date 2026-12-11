package fr.epita.equipe.itadaki.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import fr.epita.equipe.itadaki.entity.WeightEntry;
import fr.epita.equipe.itadaki.exception.InvalidRequestException;
import fr.epita.equipe.itadaki.repository.WeightRepository;

/** Suivi du poids : une pesée par jour. */
@Service
public class WeightService {

	private final WeightRepository repository;

	public WeightService(WeightRepository repository) {
		this.repository = repository;
	}

	@Transactional(readOnly = true)
	public List<WeightEntry> between(LocalDate from, LocalDate to) {
		if (from.isAfter(to)) {
			throw new InvalidRequestException("La date de début (" + from + ") est après la date de fin (" + to + ").");
		}
		return repository.findByDayBetweenOrderByDayAsc(from, to);
	}

	@Transactional
	public WeightEntry set(LocalDate day, double weightKg) {
		if (day.isAfter(HydrationService.today())) {
			throw new InvalidRequestException("La date " + day + " est dans le futur.");
		}
		double rounded = NutritionCalculator.round1(weightKg);
		WeightEntry entry = repository.findById(day).orElseGet(() -> new WeightEntry(day, rounded));
		entry.setWeightKg(rounded);
		return repository.save(entry);
	}

	@Transactional
	public void delete(LocalDate day) {
		repository.deleteById(day);
	}
}
