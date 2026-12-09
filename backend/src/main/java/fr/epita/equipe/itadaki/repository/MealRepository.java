package fr.epita.equipe.itadaki.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import fr.epita.equipe.itadaki.entity.Meal;

public interface MealRepository extends JpaRepository<Meal, Long> {

	@EntityGraph(attributePaths = "analyses")
	Optional<Meal> findWithAnalysesById(Long id);

	// Analyse courante = celle qui a le plus grand numero de tentative
	@Query(value = """
			select new fr.epita.equipe.itadaki.repository.MealSummaryView(
				m.id, m.eatenAt, a.dishName, a.calories, a.carbsG, a.fatG, a.proteinG, a.attempt)
			from Meal m join m.analyses a
			where a.attempt = (select max(a2.attempt) from Analysis a2 where a2.meal = m)
				and m.eatenAt >= :from and m.eatenAt < :to
			order by m.eatenAt desc, m.id desc
			""",
			countQuery = "select count(m) from Meal m where m.eatenAt >= :from and m.eatenAt < :to")
	Page<MealSummaryView> findSummaries(Instant from, Instant to, Pageable pageable);

	@Query("""
			select new fr.epita.equipe.itadaki.repository.MealSummaryView(
				m.id, m.eatenAt, a.dishName, a.calories, a.carbsG, a.fatG, a.proteinG, a.attempt)
			from Meal m join m.analyses a
			where a.attempt = (select max(a2.attempt) from Analysis a2 where a2.meal = m)
				and m.eatenAt >= :from and m.eatenAt < :to
			""")
	List<MealSummaryView> findCurrentBetween(Instant from, Instant to);
}
