package com.ikary.multidb.chat;

import java.util.List;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.ikary.multidb.dto.ChatReplyDto;
import com.ikary.multidb.dto.ChatStatusDto;
import com.ikary.multidb.exception.ServiceUnavailableException;
import com.ikary.multidb.service.FailoverReads;

/**
 * Regia del chatbot. Per ogni messaggio:
 *  1. chiave assente               -> 503 "non configurato" (nessuna chiamata)
 *  2. ChatGuard: fuori tema/injection -> risposta fissa di rifiuto (nessuna chiamata, nessun costo)
 *  3. ChatUsageLimiter             -> 429 se finiti i messaggi di oggi
 *  4. modello + tool sul catalogo  -> risposta + schede delle ricette citate
 * Gli errori di OpenAI (budget esaurito, chiave non valida, timeout) diventano 503 con un messaggio chiaro.
 */
@Service
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);

    /** Risposta del filtro deterministico: rifiuto + esempi di domande valide. */
    public static final String OUT_OF_SCOPE_ANSWER = SpringAiRecipeAssistant.REFUSAL
            + " Prova per esempio: «Cosa posso cucinare con uova e zucchine?» oppure «Come si prepara la carbonara?»";

    static final int MAX_RECIPE_CARDS = 6;

    private final RecipeAssistant assistant;
    private final FailoverReads reads;
    private final ChatUsageLimiter limiter;

    public ChatService(RecipeAssistant assistant, FailoverReads reads, ChatUsageLimiter limiter) {
        this.assistant = assistant;
        this.reads = reads;
        this.limiter = limiter;
    }

    public ChatStatusDto status(String username) {
        return new ChatStatusDto(assistant.isConfigured(), limiter.remaining(username), limiter.perUserLimit());
    }

    public ChatReplyDto ask(String username, String conversationId, String message) {
        if (!assistant.isConfigured()) {
            throw new ServiceUnavailableException(
                    "Chatbot non configurato: manca la chiave OpenAI (variabile OPENAI_API_KEY).");
        }
        RecipeChatTools tools = new RecipeChatTools(reads);

        ChatGuard.Verdict verdict = ChatGuard.check(message, tools.vocabulary());
        if (verdict != ChatGuard.Verdict.IN_SCOPE) {
            log.info("Chat [{}]: messaggio respinto dal filtro ({})", username, verdict);
            return new ChatReplyDto(OUT_OF_SCOPE_ANSWER, List.of(), true, limiter.remaining(username));
        }

        int remaining = limiter.tryAcquire(username);
        String answer;
        try {
            answer = assistant.answer(conversationId, message, tools);
        } catch (RuntimeException ex) {
            throw translate(ex);
        }
        if (answer == null || answer.isBlank()) {
            answer = "Non ho trovato una risposta: prova a riformulare la domanda.";
        }
        boolean refused = answer.contains(SpringAiRecipeAssistant.REFUSAL);
        return new ChatReplyDto(answer, refused ? List.of() : tools.mentionedRecipes(answer, MAX_RECIPE_CARDS),
                refused, remaining);
    }

    public void reset(String conversationId) {
        assistant.forget(conversationId);
    }

    /**
     * Gli errori del client OpenAI non hanno un tipo comune stabile: si riconoscono dal messaggio,
     * che contiene il codice di errore dell'API (es. api_key_spend_limit_exceeded).
     */
    static ServiceUnavailableException translate(RuntimeException ex) {
        String text = String.valueOf(ex.getMessage()).toLowerCase(Locale.ROOT);
        Throwable cause = ex.getCause();
        while (cause != null) {
            text += " " + String.valueOf(cause.getMessage()).toLowerCase(Locale.ROOT);
            cause = cause.getCause();
        }
        String detail;
        if (text.contains("spend_limit") || text.contains("insufficient_quota") || text.contains("credit_balance")
                || text.contains("usage_limit")) {
            detail = "Budget del chatbot esaurito per questo mese: l'amministratore deve aumentare il limite di spesa.";
        } else if (text.contains("invalid_api_key") || text.contains("incorrect api key") || text.contains("401")) {
            detail = "Chiave OpenAI non valida: controlla OPENAI_API_KEY.";
        } else {
            detail = "Il servizio di intelligenza artificiale non risponde: riprova tra poco.";
        }
        log.warn("Chat: errore del modello ({}): {}", ex.getClass().getSimpleName(), ex.getMessage());
        return new ServiceUnavailableException(detail);
    }
}
