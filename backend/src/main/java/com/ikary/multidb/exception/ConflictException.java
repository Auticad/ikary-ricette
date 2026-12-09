package com.ikary.multidb.exception;

/** Operazione in conflitto con lo stato attuale (es. email già registrata): tradotta in HTTP 409. */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
