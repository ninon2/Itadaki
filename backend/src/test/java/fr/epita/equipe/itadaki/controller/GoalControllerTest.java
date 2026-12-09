package fr.epita.equipe.itadaki.controller;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import fr.epita.equipe.itadaki.PostgresTestConfiguration;

@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestConfiguration.class)
@TestPropertySource(properties = "itadaki.storage.directory=${java.io.tmpdir}/itadaki-test-photos")
class GoalControllerTest {

	@Autowired
	MockMvcTester mvc;

	private void put(String json) {
		mvc.put().uri("/api/goal").contentType(MediaType.APPLICATION_JSON).content(json).exchange();
	}

	// Un seul test : l'objectif est unique, l'ordre des etapes compte
	@Test
	void goalIsEmptyThenDefinedThenUpdatedAndValidated() {
		assertThat(mvc.get().uri("/api/goal")).hasStatusOk().bodyJson().extractingPath("$.dailyCalories").isNull();

		assertThat(mvc.put().uri("/api/goal").contentType(MediaType.APPLICATION_JSON).content("{\"dailyCalories\": 1900}"))
			.hasStatusOk()
			.bodyJson()
			.extractingPath("$.dailyCalories")
			.isEqualTo(1900);
		assertThat(mvc.get().uri("/api/goal")).bodyJson().extractingPath("$.dailyCalories").isEqualTo(1900);

		put("{\"dailyCalories\": 1600}");
		assertThat(mvc.get().uri("/api/goal")).bodyJson().extractingPath("$.dailyCalories").isEqualTo(1600);

		for (String invalid : new String[] { "{}", "{\"dailyCalories\": 799}", "{\"dailyCalories\": 6001}",
				"{\"dailyCalories\": \"beaucoup\"}" }) {
			assertThat(mvc.put().uri("/api/goal").contentType(MediaType.APPLICATION_JSON).content(invalid))
				.as(invalid)
				.hasStatus(HttpStatus.BAD_REQUEST);
		}
		assertThat(mvc.get().uri("/api/goal")).bodyJson().extractingPath("$.dailyCalories").isEqualTo(1600);
	}
}
