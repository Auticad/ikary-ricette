package com.ikary.multidb.dto;

/**
 * Stato del chatbot per l'utente corrente (GET /api/chat/status).
 *
 * @param enabled false se manca la chiave OpenAI: il frontend lo spiega invece di mostrare errori
 */
public record ChatStatusDto(boolean enabled, int remainingToday, int maxPerDay) {
}
