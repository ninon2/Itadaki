package fr.epita.equipe.itadaki.ai;

import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import com.openai.errors.OpenAIServiceException;

import fr.epita.equipe.itadaki.dto.CoachTurn;
import fr.epita.equipe.itadaki.exception.AiUnavailableException;
import fr.epita.equipe.itadaki.service.CoachTools;

/**
 * Implémentation Spring AI : le {@link ChatClient} reçoit les {@link CoachTools} (tool calling). Sans photo :
 * les appels sont légers, ce qui ménage la limite de jetons de Groq. Le client de l'analyse de photos est un
 * autre objet, qui n'a aucun outil.
 */
@Component
public class SpringAiCoachAssistant implements CoachAssistant {

	private static final Logger log = LoggerFactory.getLogger(SpringAiCoachAssistant.class);

	private static final int MAX_ANSWER_TOKENS = 400;

	private final ChatClient chatClient;
	private final CoachTools tools;
	private final Resource systemPrompt;

	public SpringAiCoachAssistant(ChatClient.Builder builder, CoachTools tools,
			@Value("classpath:prompts/coach.st") Resource systemPrompt) {
		this.chatClient = builder.defaultTools(tools).build();
		this.tools = tools;
		this.systemPrompt = systemPrompt;
	}

	@Override
	public String answer(String question, List<CoachTurn> history) {
		long start = System.currentTimeMillis();
		try {
			String answer = chatClient.prompt()
				.system(system -> system.text(systemPrompt).param("today", tools.today().toString()).param("context", tools.contextSummary()))
				// Reponses courtes (60 mots) : on limite la sortie, Groq plafonne les jetons de sortie par minute
				.options(OpenAiChatOptions.builder().maxCompletionTokens(MAX_ANSWER_TOKENS))
				.messages(toMessages(history))
				.user(question)
				.call()
				.content();
			if (answer == null || answer.isBlank()) {
				throw new AiUnavailableException("Le coach n'a pas répondu, réessayez dans un instant.", null);
			}
			log.info("coach : réponse en {} ms", System.currentTimeMillis() - start);
			return answer.strip();
		}
		catch (AiUnavailableException e) {
			throw e;
		}
		catch (RuntimeException e) {
			log.warn("coach : échec après {} ms : {}", System.currentTimeMillis() - start, e.getMessage());
			Integer status = providerStatus(e);
			if (status != null && status == 429) {
				throw new AiUnavailableException("Limite de requêtes de l'IA atteinte, réessayez dans une minute.", e);
			}
			if (status != null && status >= 400 && status < 500) {
				throw new AiUnavailableException(
						"L'IA a refusé la requête (erreur " + status + "), vérifiez la configuration du serveur.", e);
			}
			throw new AiUnavailableException("Le coach n'a pas pu répondre, réessayez dans un instant.", e);
		}
	}

	private static List<Message> toMessages(List<CoachTurn> history) {
		List<Message> messages = new ArrayList<>();
		for (CoachTurn turn : history) {
			messages.add("assistant".equals(turn.role()) ? new AssistantMessage(turn.content())
					: new UserMessage(turn.content()));
		}
		return messages;
	}

	private static Integer providerStatus(Throwable e) {
		for (Throwable t = e; t != null; t = t.getCause()) {
			if (t instanceof OpenAIServiceException service) {
				return service.statusCode();
			}
		}
		return null;
	}
}
