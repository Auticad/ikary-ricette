package com.ikary.multidb.entity;

/**
 * Tipo di piatto (portata), usato dal filtro del catalogo.
 * Salvato come testo nella colonna recipes.course (EnumType.STRING): l'ordine dei valori non conta.
 */
public enum Course {
    ANTIPASTO,
    PRIMO,
    SECONDO,
    CONTORNO,
    DESSERT,
    /** Pizze, focacce e piadine. */
    LIEVITATO
}
