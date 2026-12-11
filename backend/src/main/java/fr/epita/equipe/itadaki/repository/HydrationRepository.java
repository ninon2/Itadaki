package fr.epita.equipe.itadaki.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import fr.epita.equipe.itadaki.entity.HydrationLog;

public interface HydrationRepository extends JpaRepository<HydrationLog, LocalDate> {

	List<HydrationLog> findByDayBetween(LocalDate from, LocalDate to);
}
