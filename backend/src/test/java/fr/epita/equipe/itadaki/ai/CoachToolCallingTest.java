package fr.epita.equipe.itadaki.ai;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;

import com.sun.net.httpserver.HttpServer;

import fr.epita.equipe.itadaki.PostgresTestConfiguration;
import fr.epita.equipe.itadaki.dto.CoachTurn;
import fr.epita.equipe.itadaki.service.GoalService;

/**
 * Vérifie la mécanique du tool calling avec un faux serveur compatible OpenAI : le modèle demande l'outil
 * getDailyGoal, Spring AI l'exécute sur la vraie base, puis renvoie le résultat au modèle.
 */
@SpringBootTest
@Import(PostgresTestConfiguration.class)
@TestPropertySource(properties = { "itadaki.storage.directory=${java.io.tmpdir}/itadaki-test-photos",
		"spring.ai.openai.api-key=cle-de-test" })
class CoachToolCallingTest {

	private static final List<String> REQUESTS = new CopyOnWriteArrayList<>();

	private static final HttpServer FAKE_AI = startFakeAi();

	private static HttpServer startFakeAi() {
		try {
			HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
			server.createContext("/", exchange -> {
				String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
				REQUESTS.add(body);
				String reply = body.contains("\"role\":\"tool\"") ? """
						{"id":"c2","object":"chat.completion","created":1,"model":"faux",
						 "choices":[{"index":0,"finish_reason":"stop",
						  "message":{"role":"assistant","content":"Votre objectif est de 1900 kcal par jour."}}],
						 "usage":{"prompt_tokens":1,"completion_tokens":1,"total_tokens":2}}"""
						: """
								{"id":"c1","object":"chat.completion","created":1,"model":"faux",
								 "choices":[{"index":0,"finish_reason":"tool_calls",
								  "message":{"role":"assistant","content":null,"tool_calls":[
								   {"id":"call_1","type":"function","function":{"name":"getDailyGoal","arguments":"{}"}}]}}],
								 "usage":{"prompt_tokens":1,"completion_tokens":1,"total_tokens":2}}""";
				byte[] bytes = reply.getBytes(StandardCharsets.UTF_8);
				exchange.getResponseHeaders().add("Content-Type", "application/json");
				exchange.sendResponseHeaders(200, bytes.length);
				exchange.getResponseBody().write(bytes);
				exchange.close();
			});
			server.start();
			return server;
		}
		catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}

	@DynamicPropertySource
	static void fakeAiUrl(DynamicPropertyRegistry registry) {
		registry.add("spring.ai.openai.base-url", () -> "http://127.0.0.1:" + FAKE_AI.getAddress().getPort() + "/v1");
	}

	@AfterAll
	static void stop() {
		FAKE_AI.stop(0);
	}

	@Autowired
	CoachAssistant assistant;

	@Autowired
	GoalService goals;

	@Test
	void theModelCallsTheGoalToolAndTheAnswerUsesItsResult() {
		goals.setDailyCalories(1900);
		REQUESTS.clear();

		String answer = assistant.answer("Quel est mon objectif ?", List.of(new CoachTurn("user", "Bonjour"), new CoachTurn("assistant", "Bonjour, je suis votre coach.")));

		assertThat(answer).isEqualTo("Votre objectif est de 1900 kcal par jour.");
		assertThat(REQUESTS).hasSize(2);
		// 1er appel : les trois outils sont proposes au modele, avec la date du jour dans la consigne
		assertThat(REQUESTS.get(0)).contains("getDailyTotals", "getWeekSummary", "getDailyGoal", "getMealsOfDay",
				"getMacroBreakdown", "getHighestAndLowestDays", "setDailyGoal", "Nous sommes le 20");
		// les donnees reelles (objectif lu en base) sont injectees dans la consigne
		assertThat(REQUESTS.get(0)).contains("Objectif quotidien : 1900 kcal");
		// l'historique de la conversation est transmis au modele avant la nouvelle question
		assertThat(REQUESTS.get(0)).contains("Bonjour, je suis votre coach.");
		// 2e appel : le resultat reel de l'outil (lu en base) est renvoye au modele
		assertThat(REQUESTS.get(1)).contains("\"role\":\"tool\"").contains("1900");
	}
}
