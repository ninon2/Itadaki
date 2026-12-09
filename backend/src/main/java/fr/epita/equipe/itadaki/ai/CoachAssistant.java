package fr.epita.equipe.itadaki.ai;

/** Coach nutritionnel : répond à une question en s'appuyant sur les données de l'utilisateur. */
public interface CoachAssistant {

	/**
	 * @throws fr.epita.equipe.itadaki.exception.AiUnavailableException si l'IA ne répond pas
	 */
	String answer(String question);
}
