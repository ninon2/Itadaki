package fr.epita.equipe.itadaki.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import fr.epita.equipe.itadaki.PostgresTestConfiguration;
import fr.epita.equipe.itadaki.ai.CoachAssistant;
import fr.epita.equipe.itadaki.exception.AiUnavailableException;

@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestConfiguration.class)
@TestPropertySource(properties = "itadaki.storage.directory=${java.io.tmpdir}/itadaki-test-photos")
class CoachControllerTest {

	@Autowired
	MockMvcTester mvc;

	@MockitoBean
	CoachAssistant assistant;

	private MockMvcTester.MockMvcRequestBuilder ask(String json) {
		return mvc.post().uri("/api/coach").contentType(MediaType.APPLICATION_JSON).content(json);
	}

	@Test
	void returnsTheCoachAnswerForATrimmedQuestion() {
		given(assistant.answer("Combien me reste-t-il ?")).willReturn("Il vous reste 754 kcal.");

		assertThat(ask("{\"question\": \"  Combien me reste-t-il ?  \"}")).hasStatusOk()
			.bodyJson()
			.extractingPath("$.answer")
			.isEqualTo("Il vous reste 754 kcal.");
	}

	@Test
	void rejectsMissingBlankTooShortAndTooLongQuestions() {
		for (String invalid : new String[] { "{}", "{\"question\": \"   \"}", "{\"question\": \"ok\"}",
				"{\"question\": \"" + "a".repeat(501) + "\"}" }) {
			assertThat(ask(invalid)).as(invalid.substring(0, Math.min(40, invalid.length()))).hasStatus(HttpStatus.BAD_REQUEST);
		}
		then(assistant).shouldHaveNoInteractions();
	}

	@Test
	void answersBadGatewayWhenTheAiIsUnavailable() {
		given(assistant.answer("Une question valable")).willThrow(new AiUnavailableException("L'IA est indisponible.", null));

		assertThat(ask("{\"question\": \"Une question valable\"}")).hasStatus(HttpStatus.BAD_GATEWAY)
			.bodyJson()
			.extractingPath("$.detail")
			.isEqualTo("L'IA est indisponible.");
	}
}
