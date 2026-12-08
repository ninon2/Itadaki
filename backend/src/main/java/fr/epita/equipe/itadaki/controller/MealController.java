package fr.epita.equipe.itadaki.controller;

import java.io.IOException;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import fr.epita.equipe.itadaki.dto.MealResponse;
import fr.epita.equipe.itadaki.dto.PhotoContent;
import fr.epita.equipe.itadaki.service.MealService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/meals")
@Tag(name = "Repas", description = "Analyse des photos de plats et consultation des repas")
public class MealController {

	private final MealService mealService;

	public MealController(MealService mealService) {
		this.mealService = mealService;
	}

	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@Operation(summary = "Envoyer une photo de plat et lancer l'analyse par l'IA",
			description = "Appel synchrone : compter 5 à 20 secondes.")
	@ApiResponse(responseCode = "201", description = "Repas créé avec sa première analyse")
	@ApiResponse(responseCode = "400", description = "Fichier absent ou qui n'est pas une image JPEG, PNG ou WebP")
	@ApiResponse(responseCode = "413", description = "Photo de plus de 10 Mo")
	@ApiResponse(responseCode = "422", description = "La photo ne montre pas de nourriture")
	@ApiResponse(responseCode = "502", description = "L'IA n'a pas répondu correctement")
	public ResponseEntity<MealResponse> create(
			@Parameter(description = "Photo du plat (JPEG, PNG ou WebP, 10 Mo maximum)") @RequestPart("photo") MultipartFile photo,
			@Parameter(description = "Moment du repas (ISO 8601), par défaut maintenant", example = "2026-12-08T12:30:00Z") @RequestParam(required = false) Instant eatenAt,
			@Parameter(description = "Indication facultative, ex. « plat végétarien »") @RequestParam(required = false) @Size(max = 500) String hint)
			throws IOException {
		MealResponse meal = mealService.create(photo.getBytes(), eatenAt, hint);
		return ResponseEntity.created(URI.create("/api/meals/" + meal.id())).body(meal);
	}

	@GetMapping("/{id}")
	@Operation(summary = "Détail d'un repas avec toutes ses analyses")
	@ApiResponse(responseCode = "404", description = "Repas inconnu")
	public MealResponse get(@PathVariable Long id) {
		return mealService.get(id);
	}

	@GetMapping("/{id}/photo")
	@Operation(summary = "Photo d'un repas", description = "Utilisable directement dans une balise <img>, cf. photoUrl")
	@ApiResponse(responseCode = "404", description = "Repas inconnu")
	public ResponseEntity<byte[]> photo(@PathVariable Long id) {
		PhotoContent photo = mealService.getPhoto(id);
		return ResponseEntity.ok()
			.contentType(MediaType.parseMediaType(photo.contentType()))
			// Une photo ne change jamais pour un id donné.
			.cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePrivate())
			.body(photo.bytes());
	}
}
