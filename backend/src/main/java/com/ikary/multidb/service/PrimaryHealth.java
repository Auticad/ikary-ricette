package com.ikary.multidb.service;

import java.util.function.LongSupplier;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.ikary.multidb.exception.ServiceUnavailableException;

/**
 * Stato del database principale, condiviso da tutte le richieste.
 *
 * Il primario NON è utilizzabile quando:
 *  - è stato simulato un guasto (interruttore manuale, pulsante di fetch-ikary), oppure
 *  - una lettura ha appena fallito per un errore di connessione: per "cooldown-ms" millisecondi
 *    le letture vanno direttamente alla riserva, senza riprovare (e senza attendere il timeout)
 *    a ogni richiesta; passato il tempo, la prima richiesta riprova il primario.
 */
@Component
public class PrimaryHealth {

    private final long cooldownMillis;
    private final LongSupplier clock;

    private volatile boolean simulatedFailure;
    private volatile long downUntil;

    @Autowired
    public PrimaryHealth(@Value("${app.failover.cooldown-ms:10000}") long cooldownMillis) {
        this(cooldownMillis, System::currentTimeMillis);
    }

    /** Costruttore per i test: l'orologio si può controllare. */
    PrimaryHealth(long cooldownMillis, LongSupplier clock) {
        this.cooldownMillis = cooldownMillis;
        this.clock = clock;
    }

    public boolean isUsable() {
        return !simulatedFailure && clock.getAsLong() >= downUntil;
    }

    public boolean isSimulatedFailure() {
        return simulatedFailure;
    }

    /** Interruttore manuale. Disattivandolo si azzera anche l'attesa: il primario viene riprovato subito. */
    public void setSimulatedFailure(boolean simulated) {
        this.simulatedFailure = simulated;
        if (!simulated) {
            this.downUntil = 0;
        }
    }

    /** Una lettura sul primario è fallita per un problema di connessione. */
    public void markFailure() {
        this.downUntil = clock.getAsLong() + cooldownMillis;
    }

    /** Una lettura sul primario è riuscita. */
    public void markRecovered() {
        this.downUntil = 0;
    }

    public DataOrigin activeOrigin() {
        return isUsable() ? DataOrigin.PRIMARY : DataOrigin.RESERVE;
    }

    /** Le scritture sono possibili solo sul primario: la riserva è in sola lettura. */
    public void requireWritable() {
        if (!isUsable()) {
            throw new ServiceUnavailableException(
                    "Database principale non disponibile: il servizio è in sola lettura, riprova più tardi");
        }
    }
}
