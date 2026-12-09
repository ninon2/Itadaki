package fr.epita.equipe.itadaki.controller;

import java.io.IOException;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import fr.epita.equipe.itadaki.dto.CorrectionRequest;
import fr.epita.equipe.itadaki.dto.MealResponse;
import fr.epita.equipe.itadaki.dto.MealSummaryResponse;
import fr.epita.equipe.itadaki.dto.PageResponse;
import fr.epita.equipe.itadaki.dto.PhotoContent;
import fr.epita.equipe.itadaki.dto.ReanalyzeRequest;
import fr.epita.equipe.itadaki.service.MealService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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

	@PostMapping("/{id}/reanalyze")
	@Operation(summary = "Signaler une erreur de l'IA et relancer l'analyse avec une indication",
			description = "La nouvelle analyse devient l'analyse courante. Appel synchrone : compter 5 à 20 secondes.")
	@ApiResponse(responseCode = "200", description = "Repas avec une analyse de plus (source AI_WITH_FEEDBACK)")
	@ApiResponse(responseCode = "400", description = "Indication absente ou hors de 3 à 500 caractères")
	@ApiResponse(responseCode = "404", description = "Repas inconnu")
	@ApiResponse(responseCode = "422", description = "L'IA estime que la photo ne montre pas de nourriture")
	@ApiResponse(responseCode = "502", description = "L'IA n'a pas répondu correctement")
	public MealResponse reanalyze(@PathVariable Long id, @Valid @RequestBody ReanalyzeRequest request) {
		return mealService.reanalyze(id, request.feedback());
	}

	@PutMapping("/{id}/correction")
	@Operation(summary = "Corriger l'analyse à la main",
			description = "Les calories sont recalculées par le serveur : 4 × glucides + 4 × protéines + 9 × lipides.")
	@ApiResponse(responseCode = "200", description = "Repas avec une analyse de plus (source USER)")
	@ApiResponse(responseCode = "400", description = "Champ manquant ou valeur négative")
	@ApiResponse(responseCode = "404", description = "Repas inconnu")
	public MealResponse correct(@PathVariable Long id, @Valid @RequestBody CorrectionRequest request) {
		return mealService.correct(id, request);
	}

	@GetMapping
	@Operation(summary = "Historique des repas, du plus récent au plus ancien",
			description = "from et to sont des jours inclus, en heure de Paris.")
	@ApiResponse(responseCode = "400", description = "Dates invalides ou from après to")
	public PageResponse<MealSummaryResponse> list(
			@Parameter(example = "2026-12-01") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@Parameter(example = "2026-12-08") @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		return mealService.list(from, to, page, size);
	}

	@DeleteMapping("/{id}")
	@Operation(summary = "Supprimer un repas, ses analyses et sa photo")
	@ApiResponse(responseCode = "204", description = "Repas supprimé")
	@ApiResponse(responseCode = "404", description = "Repas inconnu")
	public ResponseEntity<Void> delete(@PathVariable Long id) {
		mealService.delete(id);
		return ResponseEntity.noContent().build();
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
