package fr.epita.equipe.itadaki.ai;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;

/** Un ingrédient tel que l'IA l'estime : masse visible et macros pour cette masse. */
public record AiIngredient(
		@JsonProperty(required = true) @JsonPropertyDescription("Nom de l'ingrédient en français, au singulier, ex. « riz blanc cuit »") String name,
		@JsonProperty(required = true) @JsonPropertyDescription("Masse estimée de cet ingrédient dans l'assiette, en grammes") double quantityG,
		@JsonProperty(required = true) @JsonPropertyDescription("Glucides en grammes pour cette masse") double carbsG,
		@JsonProperty(required = true) @JsonPropertyDescription("Lipides en grammes pour cette masse") double fatG,
		@JsonProperty(required = true) @JsonPropertyDescription("Protéines en grammes pour cette masse") double proteinG) {
}
