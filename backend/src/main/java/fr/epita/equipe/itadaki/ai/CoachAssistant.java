package fr.epita.equipe.itadaki.ai;

import java.util.List;

import fr.epita.equipe.itadaki.dto.CoachTurn;

/** Coach nutritionnel : répond à une question en s'appuyant sur les données de l'utilisateur. */
public interface CoachAssistant {

	/**
	 * @param history derniers échanges, du plus ancien au plus récent (peut être vide)
	 * @throws fr.epita.equipe.itadaki.exception.AiUnavailableException si l'IA ne répond pas
	 */
	String answer(String question, List<CoachTurn> history);
}
