package fr.epita.equipe.itadaki.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import fr.epita.equipe.itadaki.entity.UserGoal;

public interface UserGoalRepository extends JpaRepository<UserGoal, Long> {
}
