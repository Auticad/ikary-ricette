package com.ikary.multidb.chat;

/**
 * Il modello linguistico visto dal resto dell'app. L'interfaccia separa ChatService (regole, limiti,
 * filtro) da Spring AI: nei test si sostituisce con un finto assistente, senza chiamare OpenAI.
 */
public interface RecipeAssistant {

    /** false se la chiave OpenAI non è stata impostata. */
    boolean isConfigured();

    /**
     * @param conversationId identifica la conversazione (utente + sessione) nella memoria del modello
     * @param tools          oggetto con i metodi @Tool che il modello può chiamare
     */
    String answer(String conversationId, String message, Object tools);

    /** Cancella la memoria della conversazione ("Nuova conversazione"). */
    void forget(String conversationId);
}
