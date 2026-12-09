package com.ikary.multidb.chat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;

import com.ikary.multidb.exception.TooManyRequestsException;

class ChatUsageLimiterTest {

    private final AtomicReference<Instant> now = new AtomicReference<>(Instant.parse("2026-12-09T10:00:00Z"));

    /** Orologio controllabile: si può "saltare" al giorno dopo. */
    private final Clock clock = new Clock() {
        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now.get();
        }
    };

    @Test
    void contaIMessaggiPerUtente() {
        ChatUsageLimiter limiter = new ChatUsageLimiter(2, 100, clock);

        assertEquals(1, limiter.tryAcquire("mario"));
        assertEquals(0, limiter.tryAcquire("mario"));
        assertThrows(TooManyRequestsException.class, () -> limiter.tryAcquire("mario"));
        assertEquals(1, limiter.tryAcquire("anna"), "gli altri utenti non sono toccati");
    }

    @Test
    void rispettaIlLimiteGlobaleDellApplicazione() {
        ChatUsageLimiter limiter = new ChatUsageLimiter(10, 2, clock);

        limiter.tryAcquire("mario");
        limiter.tryAcquire("anna");

        assertThrows(TooManyRequestsException.class, () -> limiter.tryAcquire("luca"));
    }

    @Test
    void ilGiornoDopoIContatoriRipartono() {
        ChatUsageLimiter limiter = new ChatUsageLimiter(1, 1, clock);
        limiter.tryAcquire("mario");
        assertEquals(0, limiter.remaining("mario"));

        now.set(Instant.parse("2026-12-10T10:00:00Z"));

        assertEquals(1, limiter.remaining("mario"));
        assertEquals(0, limiter.tryAcquire("mario"));
    }
}
