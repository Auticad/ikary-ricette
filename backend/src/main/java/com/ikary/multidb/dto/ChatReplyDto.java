package com.ikary.multidb.dto;

import java.util.List;

/**
 * Risposta del chatbot.
 *
 * @param recipes        ricette del catalogo citate nella risposta (schede cliccabili)
 * @param outOfScope     true se la domanda è stata respinta perché fuori tema
 * @param remainingToday messaggi che restano all'utente oggi
 */
public record ChatReplyDto(String answer, List<ChatRecipeDto> recipes, boolean outOfScope, int remainingToday) {
}
