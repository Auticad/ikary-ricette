package com.ikary.multidb.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/** Nessuna credenziale predefinita: senza variabile l'avvio deve fermarsi con un messaggio chiaro. */
class RequiredSecretTest {

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "${DB_PASSWORD}"})
    void valoreAssenteBloccaLAvvioIndicandoLaVariabile(String value) {
        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> RequiredSecret.require(value, "DB_PASSWORD"));
        assertTrue(ex.getMessage().contains("DB_PASSWORD"));
        assertTrue(ex.getMessage().contains("genera-env.ps1"));
    }

    @Test
    void valorePresenteVieneRestituito() {
        assertEquals("Xk7pQ2", RequiredSecret.require("Xk7pQ2", "DB_PASSWORD"));
    }

    @Test
    void passwordDegliAccountDeveAvereDa8A72Caratteri() {
        IllegalStateException corta = assertThrows(IllegalStateException.class,
                () -> RequiredSecret.requirePassword("corta", "APP_ADMIN_PASSWORD"));
        assertTrue(corta.getMessage().contains("8 a 72"));
        assertThrows(IllegalStateException.class,
                () -> RequiredSecret.requirePassword("x".repeat(73), "APP_ADMIN_PASSWORD"));
        assertEquals("abcdEFGH2345", RequiredSecret.requirePassword("abcdEFGH2345", "APP_ADMIN_PASSWORD"));
    }
}
