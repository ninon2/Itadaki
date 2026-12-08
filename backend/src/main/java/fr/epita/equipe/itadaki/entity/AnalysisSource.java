package fr.epita.equipe.itadaki.entity;

/** Origine d'une analyse. */
public enum AnalysisSource {
	/** Première analyse de la photo par l'IA. */
	AI,
	/** Nouvelle analyse par l'IA, guidée par une indication de l'utilisateur. */
	AI_WITH_FEEDBACK,
	/** Valeurs saisies à la main par l'utilisateur. */
	USER
}
