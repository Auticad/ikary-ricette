package com.ikary.multidb.exception;

/** Risorsa richiesta inesistente: tradotta in HTTP 404 da ApiExceptionHandler. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }
}
