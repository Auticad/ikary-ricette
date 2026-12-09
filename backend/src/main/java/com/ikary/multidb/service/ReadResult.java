package com.ikary.multidb.service;

/** Dati letti insieme al database che li ha forniti (il controller lo comunica al client). */
public record ReadResult<T>(T data, DataOrigin origin) {
}
