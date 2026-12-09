package com.ikary.multidb.dto;

/**
 * Stato del failover.
 *
 * @param simulated        true se il guasto è stato simulato con l'interruttore manuale
 * @param primaryAvailable true se le richieste vengono provate sul primario
 * @param activeSource     "PRIMARY" o "RESERVE": database che serve le letture in questo momento
 */
public record FailoverStatusDto(boolean simulated, boolean primaryAvailable, String activeSource) {
}
