package fr.epita.equipe.itadaki.controller;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;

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
class WellbeingControllerTest {

	@Autowired
	MockMvcTester mvc;

	private static String json(String body) {
		return body;
	}

	@Test
	void hydrationIsZeroThenSavedThenReplacedAndValidated() {
		String day = "2026-01-05";
		assertThat(mvc.get().uri("/api/hydration?date=" + day)).hasStatusOk().bodyJson().extractingPath("$.glasses").isEqualTo(0);

		assertThat(mvc.put().uri("/api/hydration").contentType(MediaType.APPLICATION_JSON)
			.content(json("{\"date\": \"" + day + "\", \"glasses\": 5}"))).hasStatusOk()
			.bodyJson().extractingPath("$.goalGlasses").isEqualTo(8);
		assertThat(mvc.get().uri("/api/hydration?date=" + day)).bodyJson().extractingPath("$.glasses").isEqualTo(5);

		mvc.put().uri("/api/hydration").contentType(MediaType.APPLICATION_JSON)
			.content(json("{\"date\": \"" + day + "\", \"glasses\": 7}")).exchange();
		assertThat(mvc.get().uri("/api/hydration?date=" + day)).bodyJson().extractingPath("$.glasses").isEqualTo(7);

		for (String invalid : new String[] { "{\"glasses\": -1}", "{\"glasses\": 31}", "{}",
				"{\"date\": \"" + LocalDate.now().plusDays(3) + "\", \"glasses\": 2}" }) {
			assertThat(mvc.put().uri("/api/hydration").contentType(MediaType.APPLICATION_JSON).content(invalid))
				.as(invalid).hasStatus(HttpStatus.BAD_REQUEST);
		}
	}

	@Test
	void weightIsSavedListedReplacedAndDeleted() {
		assertThat(mvc.put().uri("/api/weight").contentType(MediaType.APPLICATION_JSON)
			.content("{\"date\": \"2026-01-10\", \"weightKg\": 70.04}")).hasStatusOk()
			.bodyJson().extractingPath("$.weightKg").isEqualTo(70.0);
		mvc.put().uri("/api/weight").contentType(MediaType.APPLICATION_JSON)
			.content("{\"date\": \"2026-01-12\", \"weightKg\": 69.5}").exchange();
		mvc.put().uri("/api/weight").contentType(MediaType.APPLICATION_JSON)
			.content("{\"date\": \"2026-01-12\", \"weightKg\": 69.2}").exchange();

		assertThat(mvc.get().uri("/api/weight?from=2026-01-01&to=2026-01-31")).hasStatusOk().bodyJson()
			.extractingPath("$.length()").isEqualTo(2);
		assertThat(mvc.get().uri("/api/weight?from=2026-01-01&to=2026-01-31")).bodyJson()
			.extractingPath("$[1].weightKg").isEqualTo(69.2);

		assertThat(mvc.delete().uri("/api/weight/2026-01-10")).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(mvc.get().uri("/api/weight?from=2026-01-01&to=2026-01-31")).bodyJson()
			.extractingPath("$.length()").isEqualTo(1);
		assertThat(mvc.delete().uri("/api/weight/2026-01-10")).hasStatus(HttpStatus.NO_CONTENT);
	}

	@Test
	void weightRejectsInvalidValuesAndRanges() {
		for (String invalid : new String[] { "{}", "{\"weightKg\": 5}", "{\"weightKg\": 900}",
				"{\"date\": \"" + LocalDate.now().plusDays(3) + "\", \"weightKg\": 70}" }) {
			assertThat(mvc.put().uri("/api/weight").contentType(MediaType.APPLICATION_JSON).content(invalid))
				.as(invalid).hasStatus(HttpStatus.BAD_REQUEST);
		}
		assertThat(mvc.get().uri("/api/weight?from=2026-02-01&to=2026-01-01")).hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void challengesListTheFiveWeeklyChallenges() {
		assertThat(mvc.get().uri("/api/challenges")).hasStatusOk().bodyJson()
			.extractingPath("$.challenges.length()").isEqualTo(5);
	}
}
