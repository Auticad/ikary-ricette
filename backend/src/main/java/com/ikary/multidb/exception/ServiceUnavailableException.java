package com.ikary.multidb.exception;

/** Servizio temporaneamente non disponibile (es. scrittura con il primario giù): tradotta in HTTP 503. */
public class ServiceUnavailableException extends RuntimeException {
    public ServiceUnavailableException(String message) {
        super(message);
    }
}
