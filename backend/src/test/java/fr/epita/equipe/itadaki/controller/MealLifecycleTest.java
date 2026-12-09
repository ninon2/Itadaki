package fr.epita.equipe.itadaki.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import com.jayway.jsonpath.JsonPath;

import fr.epita.equipe.itadaki.PostgresTestConfiguration;
import fr.epita.equipe.itadaki.ai.AiDishAnalysis;
import fr.epita.equipe.itadaki.ai.AiIngredient;
import fr.epita.equipe.itadaki.ai.DishAnalyzer;

// Phase 2 : nouvelle analyse, correction, historique, suppression, stats (IA simulee).
// Chaque test utilise ses propres dates pour ne pas voir les repas des autres tests.
@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestConfiguration.class)
@TestPropertySource(properties = "itadaki.storage.directory=${java.io.tmpdir}/itadaki-test-photos")
class MealLifecycleTest {

	private static final byte[] JPEG = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0x10 };

	private static final AiDishAnalysis PORK = new AiDishAnalysis(true, "Porc au riz",
			List.of(new AiIngredient("porc", 150, 0, 15, 40), new AiIngredient("riz blanc cuit", 180, 50, 0.5, 5)), 0.6,
			"Viande incertaine");

	private static final AiDishAnalysis CHICKEN = new AiDishAnalysis(true, "Poulet à la crème et riz",
			List.of(new AiIngredient("poulet", 150, 0, 5, 45), new AiIngredient("crème fraîche", 30, 1, 9, 1),
					new AiIngredient("riz blanc cuit", 180, 50, 0.5, 5)),
			0.85, "Viande remplacée par du poulet, crème ajoutée");

	@Autowired
	MockMvcTester mvc;

	@MockitoBean
	DishAnalyzer analyzer;

	@BeforeEach
	void aiAnswers() {
		given(analyzer.analyze(any(), any())).willReturn(PORK);
	}

	private long createMeal(String eatenAt) {
		MvcTestResult result = mvc.post()
			.uri("/api/meals")
			.multipart()
			.file(new MockMultipartFile("photo", "plat.jpg", "image/jpeg", JPEG))
			.param("eatenAt", eatenAt)
			.exchange();
		assertThat(result).hasStatus(HttpStatus.CREATED);
		return ((Number) JsonPath.read(body(result), "$.id")).longValue();
	}

	private static String body(MvcTestResult result) {
		return new String(result.getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
	}

	@Test
	void reanalyzeSendsPreviousAnalysisAndFeedbackThenBecomesCurrent() {
		long id = createMeal("2021-01-10T12:00:00Z");
		given(analyzer.reanalyze(any(), contains("Porc au riz"), eq("C'est du poulet à la crème"))).willReturn(CHICKEN);

		MvcTestResult result = mvc.post()
			.uri("/api/meals/{id}/reanalyze", id)
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"feedback\": \"  C'est du poulet à la crème \"}")
			.exchange();

		assertThat(result).hasStatusOk();
		assertThat(result).bodyJson().extractingPath("$.analyses.length()").isEqualTo(2);
		assertThat(result).bodyJson().extractingPath("$.current.attempt").isEqualTo(2);
		assertThat(result).bodyJson().extractingPath("$.current.source").isEqualTo("AI_WITH_FEEDBACK");
		assertThat(result).bodyJson().extractingPath("$.current.feedback").isEqualTo("C'est du poulet à la crème");
		assertThat(result).bodyJson().extractingPath("$.current.dishName").isEqualTo("Poulet à la crème et riz");
		// 4 × 51 + 4 × 51 + 9 × 14.5 = 538.5
		assertThat(result).bodyJson().extractingPath("$.current.calories").isEqualTo(539);
		assertThat(result).bodyJson().extractingPath("$.analyses[0].dishName").isEqualTo("Porc au riz");
		then(analyzer).should().reanalyze(any(), contains("porc (150.0 g)"), eq("C'est du poulet à la crème"));
	}

	@Test
	void reanalyzeValidatesFeedback() {
		long id = createMeal("2021-01-11T12:00:00Z");

		assertThat(mvc.post()
			.uri("/api/meals/{id}/reanalyze", id)
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"feedback\": \"x\"}")).hasStatus(HttpStatus.BAD_REQUEST)
			.bodyJson()
			.extractingPath("$.detail")
			.asString()
			.startsWith("feedback : ");
		assertThat(mvc.post()
			.uri("/api/meals/987654/reanalyze")
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"feedback\": \"c'est du poulet\"}")).hasStatus(HttpStatus.NOT_FOUND);
	}

	@Test
	void manualCorrectionRecomputesCalories() {
		long id = createMeal("2021-01-12T12:00:00Z");

		MvcTestResult result = mvc.put()
			.uri("/api/meals/{id}/correction", id)
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
					{"dishName": "Blanquette de poulet", "ingredients": [{"name": "poulet", "quantityG": 150}],
					 "carbsG": 40, "fatG": 22, "proteinG": 38}""")
			.exchange();

		assertThat(result).hasStatusOk();
		assertThat(result).bodyJson().extractingPath("$.current.source").isEqualTo("USER");
		assertThat(result).bodyJson().extractingPath("$.current.calories").isEqualTo(510); // 160 + 152 + 198
		assertThat(result).bodyJson().extractingPath("$.current.confidence").isNull();
		assertThat(result).bodyJson().extractingPath("$.current.ingredients[0].quantityG").isEqualTo(150.0);
	}

	@Test
	void manualCorrectionRejectsNegativeValues() {
		long id = createMeal("2021-01-13T12:00:00Z");

		assertThat(mvc.put()
			.uri("/api/meals/{id}/correction", id)
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"dishName\": \"x\", \"carbsG\": -1, \"fatG\": 0, \"proteinG\": 0}"))
			.hasStatus(HttpStatus.BAD_REQUEST)
			.bodyJson()
			.extractingPath("$.detail")
			.asString()
			.contains("carbsG");
	}

	@Test
	void historyIsFilteredByParisDaysSortedAndPaginated() {
		createMeal("2021-02-01T08:00:00Z");
		long lunch = createMeal("2021-02-02T12:00:00Z");
		long lateDinner = createMeal("2021-02-02T22:30:00Z"); // 23 h 30 a Paris : encore le 2 fevrier
		createMeal("2021-02-02T23:30:00Z"); // 0 h 30 a Paris : deja le 3 fevrier

		MvcTestResult page0 = mvc.get().uri("/api/meals?from=2021-02-02&to=2021-02-02&page=0&size=1").exchange();

		assertThat(page0).hasStatusOk();
		assertThat(page0).bodyJson().extractingPath("$.page.totalElements").isEqualTo(2);
		assertThat(page0).bodyJson().extractingPath("$.page.totalPages").isEqualTo(2);
		assertThat(page0).bodyJson().extractingPath("$.content[0].id").isEqualTo((int) lateDinner);
		assertThat(page0).bodyJson().extractingPath("$.content[0].photoUrl").isEqualTo("/api/meals/" + lateDinner + "/photo");
		assertThat(page0).bodyJson().extractingPath("$.content[0].dishName").isEqualTo("Porc au riz");
		assertThat(page0).bodyJson().extractingPath("$.content[0].attempts").isEqualTo(1);
		assertThat(mvc.get().uri("/api/meals?from=2021-02-02&to=2021-02-02&page=1&size=1")).bodyJson()
			.extractingPath("$.content[0].id")
			.isEqualTo((int) lunch);
	}

	@Test
	void historyShowsCurrentAnalysis() {
		long id = createMeal("2021-03-01T12:00:00Z");
		mvc.put()
			.uri("/api/meals/{id}/correction", id)
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"dishName\": \"Salade\", \"carbsG\": 10, \"fatG\": 5, \"proteinG\": 3}")
			.exchange();

		assertThat(mvc.get().uri("/api/meals?from=2021-03-01&to=2021-03-01")).bodyJson()
			.extractingPath("$.content[0]")
			.satisfies(meal -> assertThat(meal.toString()).contains("dishName=Salade", "calories=97", "attempts=2"));
	}

	@Test
	void historyRejectsInvertedRange() {
		assertThat(mvc.get().uri("/api/meals?from=2021-02-03&to=2021-02-01")).hasStatus(HttpStatus.BAD_REQUEST);
		assertThat(mvc.get().uri("/api/meals?size=500")).hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void deleteRemovesMealAndPhoto() {
		long id = createMeal("2021-04-01T12:00:00Z");

		assertThat(mvc.delete().uri("/api/meals/{id}", id)).hasStatus(HttpStatus.NO_CONTENT);
		assertThat(mvc.get().uri("/api/meals/{id}", id)).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(mvc.get().uri("/api/meals/{id}/photo", id)).hasStatus(HttpStatus.NOT_FOUND);
		assertThat(mvc.delete().uri("/api/meals/{id}", id)).hasStatus(HttpStatus.NOT_FOUND);
	}

	@Test
	void dailyStatsAreZeroFilledAndUseCurrentAnalysis() {
		createMeal("2021-05-02T07:00:00Z");
		long corrected = createMeal("2021-05-02T19:00:00Z");
		mvc.put()
			.uri("/api/meals/{id}/correction", corrected)
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"dishName\": \"Soupe\", \"carbsG\": 20, \"fatG\": 2, \"proteinG\": 5}")
			.exchange();

		MvcTestResult result = mvc.get().uri("/api/stats/daily?from=2021-05-01&to=2021-05-03").exchange();

		assertThat(result).hasStatusOk();
		assertThat(result).bodyJson().extractingPath("$.length()").isEqualTo(3);
		assertThat(result).bodyJson().extractingPath("$[0].date").isEqualTo("2021-05-01");
		assertThat(result).bodyJson().extractingPath("$[0].mealCount").isEqualTo(0);
		assertThat(result).bodyJson().extractingPath("$[0].calories").isEqualTo(0);
		assertThat(result).bodyJson().extractingPath("$[1].mealCount").isEqualTo(2);
		// porc au riz : 4 × 50 + 4 × 45 + 9 × 15.5 = 519.5 → 520 ; soupe : 80 + 20 + 18 = 118
		assertThat(result).bodyJson().extractingPath("$[1].calories").isEqualTo(638);
		assertThat(result).bodyJson().extractingPath("$[1].carbsG").isEqualTo(70.0);
		assertThat(result).bodyJson().extractingPath("$[2].mealCount").isEqualTo(0);
	}

	@Test
	void dailyStatsValidateRange() {
		assertThat(mvc.get().uri("/api/stats/daily?from=2021-01-01&to=2021-06-01")).hasStatus(HttpStatus.BAD_REQUEST)
			.bodyJson()
			.extractingPath("$.detail")
			.asString()
			.contains("92 jours");
		assertThat(mvc.get().uri("/api/stats/daily?from=2021-01-01")).hasStatus(HttpStatus.BAD_REQUEST);
	}
}
