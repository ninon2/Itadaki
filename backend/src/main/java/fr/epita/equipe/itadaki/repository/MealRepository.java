package fr.epita.equipe.itadaki.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import fr.epita.equipe.itadaki.entity.Meal;

public interface MealRepository extends JpaRepository<Meal, Long> {

	@EntityGraph(attributePaths = "analyses")
	Optional<Meal> findWithAnalysesById(Long id);
}
