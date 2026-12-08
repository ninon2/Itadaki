package fr.epita.equipe.itadaki.ai;

/** Analyse nutritionnelle d'une photo de plat par un modèle multimodal. */
public interface DishAnalyzer {

	/**
	 * Première analyse.
	 * @param hint indication facultative de l'utilisateur (peut être nulle)
	 */
	AiDishAnalysis analyze(DishPhoto photo, String hint);

	/**
	 * Nouvelle analyse après que l'utilisateur a signalé une erreur.
	 * @param previousAnalysis résumé textuel de l'analyse contestée
	 * @param feedback indication de l'utilisateur, prioritaire sur l'analyse précédente
	 */
	AiDishAnalysis reanalyze(DishPhoto photo, String previousAnalysis, String feedback);
}
