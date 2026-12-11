package fr.epita.equipe.itadaki.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import fr.epita.equipe.itadaki.dto.DailyStatsResponse;
import fr.epita.equipe.itadaki.repository.MealRepository;
import fr.epita.equipe.itadaki.repository.MealSummaryView;

@Service
public class StatsService {

	static final int MAX_DAYS = 92;

	private final MealRepository repository;

	public StatsService(MealRepository repository) {
		this.repository = repository;
	}

	// Un element par jour de l'intervalle, jours sans repas compris (valeurs a 0)
	@Transactional(readOnly = true)
	public List<DailyStatsResponse> daily(LocalDate from, LocalDate to) {
		DateRange range = DateRange.limited(from, to, MAX_DAYS);

		Map<LocalDate, Totals> byDay = new TreeMap<>();
		for (LocalDate day = range.from(); !day.isAfter(range.to()); day = day.plusDays(1)) {
			byDay.put(day, new Totals());
		}
		for (MealSummaryView meal : repository.findCurrentBetween(range.start(), range.end())) {
			byDay.get(DateRange.dayOf(meal.eatenAt())).add(meal);
		}

		List<DailyStatsResponse> result = new ArrayList<>(byDay.size());
		byDay.forEach((day, t) -> result.add(new DailyStatsResponse(day, t.meals, t.calories,
				NutritionCalculator.round1(t.carbs), NutritionCalculator.round1(t.fat),
				NutritionCalculator.round1(t.protein))));
		return result;
	}

	/** Repas d'un jour (analyse courante), du plus ancien au plus récent. */
	@Transactional(readOnly = true)
	public List<MealSummaryView> mealsOfDay(LocalDate day) {
		return meals(day, day);
	}

	/** Repas d'un intervalle de jours (analyse courante), du plus ancien au plus récent. */
	@Transactional(readOnly = true)
	public List<MealSummaryView> meals(LocalDate from, LocalDate to) {
		DateRange range = DateRange.limited(from, to, MAX_DAYS);
		return repository.findCurrentBetween(range.start(), range.end())
			.stream()
			.sorted(Comparator.comparing(MealSummaryView::eatenAt).thenComparing(MealSummaryView::id))
			.toList();
	}

	private static final class Totals {

		int meals;
		int calories;
		double carbs;
		double fat;
		double protein;

		void add(MealSummaryView meal) {
			meals++;
			calories += meal.calories();
			carbs += meal.carbsG();
			fat += meal.fatG();
			protein += meal.proteinG();
		}
	}
}
