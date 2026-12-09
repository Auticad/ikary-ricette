package com.ikary.multidb.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.ikary.multidb.exception.ServiceUnavailableException;

class PrimaryHealthTest {

    private final AtomicLong now = new AtomicLong(1_000);
    private PrimaryHealth health;

    @BeforeEach
    void setUp() {
        health = new PrimaryHealth(10_000, now::get);
    }

    @Test
    void inizialmenteIlPrimarioEUtilizzabileESiScrive() {
        assertTrue(health.isUsable());
        assertEquals(DataOrigin.PRIMARY, health.activeOrigin());
        assertDoesNotThrow(health::requireWritable);
    }

    @Test
    void dopoUnErroreIlPrimarioNonEUtilizzabilePerIlTempoDiAttesa() {
        health.markFailure();

        assertFalse(health.isUsable());
        assertEquals(DataOrigin.RESERVE, health.activeOrigin());

        now.addAndGet(9_999);
        assertFalse(health.isUsable());

        now.addAndGet(1);
        assertTrue(health.isUsable());
    }

    @Test
    void unaLetturaRiuscitaAzzeraLAttesa() {
        health.markFailure();
        health.markRecovered();

        assertTrue(health.isUsable());
    }

    @Test
    void laSimulazioneBloccaLeScrittureEPuoEssereDisattivata() {
        health.setSimulatedFailure(true);

        assertFalse(health.isUsable());
        assertTrue(health.isSimulatedFailure());
        assertEquals(DataOrigin.RESERVE, health.activeOrigin());
        assertThrows(ServiceUnavailableException.class, health::requireWritable);

        health.setSimulatedFailure(false);

        assertTrue(health.isUsable());
        assertDoesNotThrow(health::requireWritable);
    }

    @Test
    void disattivareLaSimulazioneAzzeraAncheLAttesaAutomatica() {
        health.markFailure();
        health.setSimulatedFailure(true);

        health.setSimulatedFailure(false);

        assertTrue(health.isUsable());
    }
}
