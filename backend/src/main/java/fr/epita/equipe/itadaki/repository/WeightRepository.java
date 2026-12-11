package fr.epita.equipe.itadaki.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import fr.epita.equipe.itadaki.entity.WeightEntry;

public interface WeightRepository extends JpaRepository<WeightEntry, LocalDate> {

	List<WeightEntry> findByDayBetweenOrderByDayAsc(LocalDate from, LocalDate to);
}
