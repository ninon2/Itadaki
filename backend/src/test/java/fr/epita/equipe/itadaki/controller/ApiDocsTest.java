package fr.epita.equipe.itadaki.controller;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import fr.epita.equipe.itadaki.PostgresTestConfiguration;

@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestConfiguration.class)
@TestPropertySource(properties = "itadaki.storage.directory=${java.io.tmpdir}/itadaki-test-photos")
class ApiDocsTest {

	@Autowired
	MockMvcTester mvc;

	// Garde-fou : un conflit de versions swagger rendait /v3/api-docs en 500 (Swagger UI vide)
	@Test
	void openApiDescriptionIsServedAndListsTheEndpoints() {
		assertThat(mvc.get().uri("/v3/api-docs")).hasStatusOk().bodyText().contains("\"openapi\"", "/api/meals", "/api/coach", "/api/goal");
	}
}
