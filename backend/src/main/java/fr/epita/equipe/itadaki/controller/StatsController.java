package fr.epita.equipe.itadaki.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import fr.epita.equipe.itadaki.dto.DailyStatsResponse;
import fr.epita.equipe.itadaki.service.StatsService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/stats")
@Tag(name = "Statistiques", description = "Évolution de la consommation")
public class StatsController {

	private final StatsService statsService;

	public StatsController(StatsService statsService) {
		this.statsService = statsService;
	}

	@GetMapping("/daily")
	@Operation(summary = "Totaux par jour (analyse courante de chaque repas)",
			description = "Un élément par jour de l'intervalle, jours sans repas compris. Jours en heure de Paris, 92 jours maximum.")
	@ApiResponse(responseCode = "400", description = "Dates absentes ou invalides, from après to, ou plus de 92 jours")
	public List<DailyStatsResponse> daily(
			@Parameter(example = "2026-12-01") @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@Parameter(example = "2026-12-08") @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
		return statsService.daily(from, to);
	}
}
