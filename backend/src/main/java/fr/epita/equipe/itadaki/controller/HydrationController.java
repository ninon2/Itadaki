package fr.epita.equipe.itadaki.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import fr.epita.equipe.itadaki.dto.HydrationRequest;
import fr.epita.equipe.itadaki.dto.HydrationResponse;
import fr.epita.equipe.itadaki.service.HydrationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/hydration")
@Tag(name = "Bien-être", description = "Hydratation, poids et défis de la semaine")
public class HydrationController {

	private final HydrationService service;

	public HydrationController(HydrationService service) {
		this.service = service;
	}

	@GetMapping
	@Operation(summary = "Verres d'eau d'un jour", description = "Aujourd'hui (heure de Paris) si la date est absente. Objectif : 8 verres.")
	public HydrationResponse get(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
		LocalDate day = date != null ? date : HydrationService.today();
		return new HydrationResponse(day, service.glasses(day), HydrationService.GOAL_GLASSES);
	}

	@PutMapping
	@Operation(summary = "Enregistrer le nombre de verres d'un jour", description = "Remplace la valeur du jour (0 à 30).")
	@ApiResponse(responseCode = "400", description = "Nombre hors limites ou date dans le futur")
	public HydrationResponse set(@Valid @RequestBody HydrationRequest request) {
		LocalDate day = request.date() != null ? request.date() : HydrationService.today();
		return new HydrationResponse(day, service.setGlasses(day, request.glasses()), HydrationService.GOAL_GLASSES);
	}
}
