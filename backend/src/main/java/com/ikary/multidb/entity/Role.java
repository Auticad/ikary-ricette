package com.ikary.multidb.entity;

/**
 * Ruoli applicativi. Spring Security li espone come authority "ROLE_ADMIN" e "ROLE_USER".
 *  - ADMIN: tutto, compresa la gestione degli utenti, della dispensa e del simulatore di guasto
 *  - USER : sola consultazione del catalogo ricette (e, dalla fase 3, il chatbot)
 */
public enum Role {
    ADMIN,
    USER
}
