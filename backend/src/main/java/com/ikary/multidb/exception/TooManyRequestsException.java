package com.ikary.multidb.exception;

/** Limite di utilizzo raggiunto (es. messaggi giornalieri del chatbot): tradotta in HTTP 429. */
public class TooManyRequestsException extends RuntimeException {
    public TooManyRequestsException(String message) {
        super(message);
    }
}
