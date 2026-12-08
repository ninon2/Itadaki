package fr.epita.equipe.itadaki.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;

/** En-tête de la documentation Swagger : http://localhost:8080/swagger-ui.html */
@Configuration
public class OpenApiConfig {

	@Bean
	OpenAPI itadakiOpenApi() {
		return new OpenAPI().info(new Info().title("Itadaki API")
			.version("v1")
			.description("Analyse nutritionnelle de photos de plats par IA (Spring AI). Contrat : docs/API.md"));
	}
}
