package fr.epita.equipe.itadaki.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import fr.epita.equipe.itadaki.dto.GoalRequest;
import fr.epita.equipe.itadaki.dto.GoalResponse;
import fr.epita.equipe.itadaki.service.GoalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/goal")
@Tag(name = "Objectif", description = "Objectif calorique quotidien")
public class GoalController {

	private final GoalService goalService;

	public GoalController(GoalService goalService) {
		this.goalService = goalService;
	}

	@GetMapping
	@Operation(summary = "Lire l'objectif calorique", description = "dailyCalories vaut null tant qu'aucun objectif n'est défini.")
	public GoalResponse get() {
		return new GoalResponse(goalService.dailyCalories().orElse(null));
	}

	@PutMapping
	@Operation(summary = "Définir l'objectif calorique", description = "Entier de 800 à 6000 kcal par jour.")
	@ApiResponse(responseCode = "400", description = "Valeur absente ou hors limites")
	public GoalResponse set(@Valid @RequestBody GoalRequest request) {
		return new GoalResponse(goalService.setDailyCalories(request.dailyCalories()));
	}
}
