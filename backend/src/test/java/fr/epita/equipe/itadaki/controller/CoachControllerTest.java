package fr.epita.equipe.itadaki.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import java.util.List;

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
import fr.epita.equipe.itadaki.dto.CoachTurn;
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
		given(assistant.answer("Combien me reste-t-il ?", List.of())).willReturn("Il vous reste 754 kcal.");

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
		given(assistant.answer(eq("Une question valable"), anyList())).willThrow(new AiUnavailableException("L'IA est indisponible.", null));

		assertThat(ask("{\"question\": \"Une question valable\"}")).hasStatus(HttpStatus.BAD_GATEWAY)
			.bodyJson()
			.extractingPath("$.detail")
			.isEqualTo("L'IA est indisponible.");
	}

	@Test
	void passesTheConversationHistoryToTheCoach() {
		given(assistant.answer("Et hier ?", List.of(new CoachTurn("user", "Combien aujourd'hui ?"),
				new CoachTurn("assistant", "1125 kcal."))))
			.willReturn("Hier : 400 kcal.");

		assertThat(ask("""
				{"question": "Et hier ?", "history": [
				  {"role": "user", "content": "Combien aujourd'hui ?"},
				  {"role": "assistant", "content": "1125 kcal."}]}""")).hasStatusOk()
			.bodyJson()
			.extractingPath("$.answer")
			.isEqualTo("Hier : 400 kcal.");
	}

	@Test
	void rejectsAnInvalidHistory() {
		String tooMany = "{\"role\": \"user\", \"content\": \"ok\"},".repeat(11);
		for (String invalid : new String[] {
				"{\"question\": \"Une question\", \"history\": [{\"role\": \"system\", \"content\": \"x\"}]}",
				"{\"question\": \"Une question\", \"history\": [{\"role\": \"user\", \"content\": \"\"}]}",
				"{\"question\": \"Une question\", \"history\": [" + tooMany.substring(0, tooMany.length() - 1) + "]}" }) {
			assertThat(ask(invalid)).hasStatus(HttpStatus.BAD_REQUEST);
		}
		then(assistant).shouldHaveNoInteractions();
	}
}
