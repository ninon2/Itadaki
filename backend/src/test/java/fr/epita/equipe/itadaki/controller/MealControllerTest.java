package fr.epita.equipe.itadaki.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.BDDMockito.given;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import fr.epita.equipe.itadaki.PostgresTestConfiguration;
import fr.epita.equipe.itadaki.ai.AiDishAnalysis;
import fr.epita.equipe.itadaki.ai.AiIngredient;
import fr.epita.equipe.itadaki.ai.DishAnalyzer;

/** Parcours complet HTTP → service → PostgreSQL, avec l'IA simulée. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestConfiguration.class)
@TestPropertySource(properties = "itadaki.storage.directory=${java.io.tmpdir}/itadaki-test-photos")
class MealControllerTest {

	private static final byte[] JPEG = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0x10 };

	@Autowired
	MockMvcTester mvc;

	@MockitoBean
	DishAnalyzer analyzer;

	@Test
	void createsMealWithTotalsComputedFromIngredients() {
		given(analyzer.analyze(any(), isNull())).willReturn(new AiDishAnalysis(true, "Riz au poulet",
				List.of(new AiIngredient("riz blanc cuit", 180, 50.4, 0.5, 4.9),
						new AiIngredient("poulet", 150, 0, 5.4, 46.5)),
				0.8, "Portion moyenne"));

		var result = mvc.post().uri("/api/meals").multipart().file(new MockMultipartFile("photo", "plat.jpg", "image/jpeg", JPEG)).exchange();

		assertThat(result).hasStatus(HttpStatus.CREATED);
		assertThat(result).bodyJson().extractingPath("$.current.dishName").isEqualTo("Riz au poulet");
		assertThat(result).bodyJson().extractingPath("$.current.calories").isEqualTo(460);
		assertThat(result).bodyJson().extractingPath("$.current.source").isEqualTo("AI");
		assertThat(result).bodyJson().extractingPath("$.analyses.length()").isEqualTo(1);

		String id = String.valueOf(com.jayway.jsonpath.JsonPath.<Integer>read(new String(result.getResponse().getContentAsByteArray(), java.nio.charset.StandardCharsets.UTF_8), "$.id"));
		assertThat(mvc.get().uri("/api/meals/" + id)).hasStatusOk().bodyJson().extractingPath("$.current.ingredients.length()").isEqualTo(2);
		assertThat(mvc.get().uri("/api/meals/" + id + "/photo")).hasStatusOk().hasContentType("image/jpeg");
	}

	@Test
	void notFoodGives422AndSavesNothing() {
		given(analyzer.analyze(any(), any())).willReturn(new AiDishAnalysis(false, "", List.of(), 0.9, "un clavier"));

		var result = mvc.post().uri("/api/meals").multipart().file(new MockMultipartFile("photo", "x.jpg", "image/jpeg", JPEG)).exchange();

		assertThat(result).hasStatus(HttpStatus.UNPROCESSABLE_CONTENT);
		assertThat(result).bodyJson().extractingPath("$.detail").asString().contains("un clavier");
	}

	@Test
	void rejectsNonImage() {
		var result = mvc.post().uri("/api/meals").multipart()
			.file(new MockMultipartFile("photo", "x.jpg", "image/jpeg", "pas une image".getBytes())).exchange();

		assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
	}

	@Test
	void unknownMealGives404() {
		assertThat(mvc.get().uri("/api/meals/987654")).hasStatus(HttpStatus.NOT_FOUND)
			.bodyJson().extractingPath("$.detail").isEqualTo("Repas 987654 introuvable");
	}
}
