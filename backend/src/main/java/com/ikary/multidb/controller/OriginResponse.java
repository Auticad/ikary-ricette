package com.ikary.multidb.controller;

import org.springframework.http.ResponseEntity;

import com.ikary.multidb.service.ReadResult;

/** Aggiunge alla risposta l'intestazione che indica quale database ha fornito i dati. */
public final class OriginResponse {

    /** PRIMARY (ikary_db su Docker) oppure RESERVE (copia di riserva su altro_db). */
    public static final String HEADER = "X-Data-Source";

    private OriginResponse() {
    }

    public static <T> ResponseEntity<T> of(ReadResult<T> result) {
        return ResponseEntity.ok().header(HEADER, result.origin().name()).body(result.data());
    }
}
