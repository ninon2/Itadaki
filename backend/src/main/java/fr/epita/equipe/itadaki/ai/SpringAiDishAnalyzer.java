package fr.epita.equipe.itadaki.ai;

import java.util.function.Consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.springframework.util.MimeType;

import com.openai.errors.OpenAIServiceException;

import fr.epita.equipe.itadaki.exception.AiUnavailableException;

/**
 * Implémentation Spring AI : un {@link ChatClient} configuré par application.properties (Groq, via
 * son API compatible OpenAI), la photo jointe au message, et une sortie structurée
 * ({@code .entity(AiDishAnalysis.class)}).
 */
@Component
public class SpringAiDishAnalyzer implements DishAnalyzer {

	private static final Logger log = LoggerFactory.getLogger(SpringAiDishAnalyzer.class);

	/** Un nouvel essai si la réponse est illisible ou incohérente, puis on abandonne (502). */
	private static final int MAX_ATTEMPTS = 2;

	private final ChatClient chatClient;
	private final Resource analyzePrompt;
	private final Resource reanalyzePrompt;

	public SpringAiDishAnalyzer(ChatClient.Builder builder,
			@Value("classpath:prompts/system.st") Resource systemPrompt,
			@Value("classpath:prompts/analyze.st") Resource analyzePrompt,
			@Value("classpath:prompts/reanalyze.st") Resource reanalyzePrompt) {
		this.chatClient = builder.defaultSystem(systemPrompt).build();
		this.analyzePrompt = analyzePrompt;
		this.reanalyzePrompt = reanalyzePrompt;
	}

	@Override
	public AiDishAnalysis analyze(DishPhoto photo, String hint) {
		DishPhoto sent = ImageCompressor.shrinkIfNeeded(photo);
		return call("analyse", user -> user.text(analyzePrompt)
			.param("hint", hint == null ? "" : hint)
			.media(MimeType.valueOf(sent.contentType()), new ByteArrayResource(sent.bytes())));
	}

	@Override
	public AiDishAnalysis reanalyze(DishPhoto photo, String previousAnalysis, String feedback) {
		DishPhoto sent = ImageCompressor.shrinkIfNeeded(photo);
		return call("nouvelle analyse", user -> user.text(reanalyzePrompt)
			.param("previous", previousAnalysis)
			.param("feedback", feedback)
			.media(MimeType.valueOf(sent.contentType()), new ByteArrayResource(sent.bytes())));
	}

	private AiDishAnalysis call(String label, Consumer<ChatClient.PromptUserSpec> userMessage) {
		RuntimeException lastError = null;
		for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
			long start = System.currentTimeMillis();
			try {
				AiDishAnalysis result = chatClient.prompt().user(userMessage).call().entity(AiDishAnalysis.class);
				AnalysisSanityCheck.verify(result);
				log.info("{} : « {} », {} ingrédients, confiance {}, en {} ms (essai {})", label,
						result.dishName(), result.ingredients().size(), result.confidence(),
						System.currentTimeMillis() - start, attempt);
				return result;
			}
			catch (RuntimeException e) {
				lastError = e;
				log.warn("{} : essai {} sur {} en échec après {} ms : {}", label, attempt, MAX_ATTEMPTS,
						System.currentTimeMillis() - start, e.getMessage());
				// Erreur du fournisseur (quota, clé) : le SDK a déjà réessayé, un essai de plus ne servirait à rien.
				Integer status = providerStatus(e);
				if (status != null && status == 429) {
					throw new AiUnavailableException(
							"Limite de requêtes de l'IA atteinte, réessayez dans une minute.", e);
				}
				if (status != null && status >= 400 && status < 500) {
					throw new AiUnavailableException("L'IA a refusé la requête (erreur " + status
							+ "), vérifiez la configuration du serveur.", e);
				}
			}
		}
		throw new AiUnavailableException("L'IA n'a pas pu analyser la photo, réessayez dans un instant.", lastError);
	}

	/** Code HTTP renvoyé par le fournisseur d'IA, s'il y en a un dans la chaîne des causes. */
	private static Integer providerStatus(Throwable e) {
		for (Throwable t = e; t != null; t = t.getCause()) {
			if (t instanceof OpenAIServiceException service) {
				return service.statusCode();
			}
		}
		return null;
	}
}
