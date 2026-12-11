package fr.epita.equipe.itadaki.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import fr.epita.equipe.itadaki.dto.WeightEntryResponse;
import fr.epita.equipe.itadaki.dto.WeightRequest;
import fr.epita.equipe.itadaki.entity.WeightEntry;
import fr.epita.equipe.itadaki.service.WeightService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/weight")
@Tag(name = "Bien-être", description = "Hydratation, poids et défis de la semaine")
public class WeightController {

	private static final int DEFAULT_DAYS = 90;

	private final WeightService service;

	public WeightController(WeightService service) {
		this.service = service;
	}

	@GetMapping
	@Operation(summary = "Historique du poids", description = "Du plus ancien au plus récent. 90 derniers jours par défaut.")
	public List<WeightEntryResponse> list(
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
		LocalDate end = to != null ? to : fr.epita.equipe.itadaki.service.HydrationService.today();
		LocalDate start = from != null ? from : end.minusDays(DEFAULT_DAYS - 1L);
		return service.between(start, end).stream().map(WeightController::toResponse).toList();
	}

	@PutMapping
	@Operation(summary = "Enregistrer une pesée", description = "Une pesée par jour : une nouvelle saisie remplace la précédente. 20 à 400 kg.")
	@ApiResponse(responseCode = "400", description = "Poids hors limites ou date dans le futur")
	public WeightEntryResponse set(@Valid @RequestBody WeightRequest request) {
		LocalDate day = request.date() != null ? request.date() : fr.epita.equipe.itadaki.service.HydrationService.today();
		return toResponse(service.set(day, request.weightKg()));
	}

	@DeleteMapping("/{date}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	@Operation(summary = "Supprimer la pesée d'un jour", description = "Sans effet si aucune pesée ce jour-là.")
	public void delete(@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
		service.delete(date);
	}

	private static WeightEntryResponse toResponse(WeightEntry entry) {
		return new WeightEntryResponse(entry.getDay(), entry.getWeightKg());
	}
}
