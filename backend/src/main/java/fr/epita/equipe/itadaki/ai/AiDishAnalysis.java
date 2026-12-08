package fr.epita.equipe.itadaki.ai;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;

/**
 * Sortie structurée demandée au modèle IA.
 * Spring AI en dérive un schéma JSON qu'il ajoute au prompt,
 * puis convertit la réponse en cet objet.
 */
public record AiDishAnalysis(
		@JsonProperty(required = true) @JsonPropertyDescription("true si la photo montre de la nourriture ou une boisson, false sinon") boolean food,
		@JsonProperty(required = true) @JsonPropertyDescription("Nom court et usuel du plat en français, ex. « Poulet basquaise et riz »") String dishName,
		@JsonProperty(required = true) @JsonPropertyDescription("Ingrédients visibles uniquement ; liste vide si food est false") List<AiIngredient> ingredients,
		@JsonProperty(required = true) @JsonPropertyDescription("Confiance globale dans l'identification et les quantités, entre 0 et 1") double confidence,
		@JsonProperty(required = true) @JsonPropertyDescription("Une ou deux phrases en français : hypothèses sur la portion et la cuisson, doutes éventuels ; si food est false, ce que montre la photo") String comment) {
}
