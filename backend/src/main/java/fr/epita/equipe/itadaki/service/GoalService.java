package fr.epita.equipe.itadaki.service;

import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import fr.epita.equipe.itadaki.entity.UserGoal;
import fr.epita.equipe.itadaki.repository.UserGoalRepository;

/** Objectif calorique quotidien de l'utilisateur. */
@Service
public class GoalService {

	private final UserGoalRepository repository;

	public GoalService(UserGoalRepository repository) {
		this.repository = repository;
	}

	/** Objectif en kcal, ou vide si l'utilisateur n'en a pas défini. */
	@Transactional(readOnly = true)
	public Optional<Integer> dailyCalories() {
		return repository.findById(UserGoal.SINGLETON_ID).map(UserGoal::getDailyCalories);
	}

	@Transactional
	public int setDailyCalories(int dailyCalories) {
		UserGoal goal = repository.findById(UserGoal.SINGLETON_ID).orElseGet(() -> new UserGoal(dailyCalories));
		goal.setDailyCalories(dailyCalories);
		return repository.save(goal).getDailyCalories();
	}
}
