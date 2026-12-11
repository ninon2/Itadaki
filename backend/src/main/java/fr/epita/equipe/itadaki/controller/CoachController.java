package fr.epita.equipe.itadaki.controller;

import java.util.List;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import fr.epita.equipe.itadaki.ai.CoachAssistant;
import fr.epita.equipe.itadaki.dto.CoachRequest;
import fr.epita.equipe.itadaki.dto.CoachResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/coach")
@Tag(name = "Coach", description = "Coach nutritionnel : l'IA répond en consultant vos repas et votre objectif")
public class CoachController {

	private final CoachAssistant assistant;

	public CoachController(CoachAssistant assistant) {
		this.assistant = assistant;
	}

	@PostMapping
	@Operation(summary = "Poser une question au coach",
			description = "Synchrone, 5 à 20 s. Le back ne stocke aucune conversation : le front renvoie les derniers échanges "
					+ "dans « history ». L'IA appelle des outils (totaux, repas d'un jour, macros, objectif) pour ne pas inventer de chiffres.")
	@ApiResponse(responseCode = "400", description = "Question absente ou hors de 3 à 500 caractères")
	@ApiResponse(responseCode = "502", description = "L'IA ne répond pas")
	public CoachResponse ask(@Valid @RequestBody CoachRequest request) {
		return new CoachResponse(assistant.answer(request.question().strip(),
				request.history() == null ? List.of() : request.history()));
	}
}
