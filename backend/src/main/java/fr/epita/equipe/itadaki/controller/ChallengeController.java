package fr.epita.equipe.itadaki.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import fr.epita.equipe.itadaki.dto.WeeklyChallengesResponse;
import fr.epita.equipe.itadaki.service.ChallengeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/challenges")
@Tag(name = "Bien-être", description = "Hydratation, poids et défis de la semaine")
public class ChallengeController {

	private final ChallengeService service;

	public ChallengeController(ChallengeService service) {
		this.service = service;
	}

	@GetMapping
	@Operation(summary = "Défis de la semaine en cours",
			description = "Du lundi au dimanche (heure de Paris). Calculés à partir des repas, de l'eau, du poids et de l'objectif.")
	public WeeklyChallengesResponse current() {
		return service.currentWeek();
	}
}
