package com.ikary.multidb.chat;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.ikary.multidb.exception.TooManyRequestsException;

/**
 * Secondo argine del budget, dentro l'app (il primo è il tetto di spesa sulla chiave OpenAI):
 * conta i messaggi INVIATI AL MODELLO per utente e in totale, e si azzera ogni giorno a mezzanotte
 * (ora italiana). I messaggi respinti dal filtro di ambito non costano nulla e non vengono contati.
 *
 * In memoria: un riavvio del backend azzera i contatori (accettabile per un progetto didattico).
 */
@Component
public class ChatUsageLimiter {

    private final int perUserLimit;
    private final int globalLimit;
    private final Clock clock;

    private LocalDate day;
    private final Map<String, Integer> perUser = new HashMap<>();
    private int global;

    @Autowired
    public ChatUsageLimiter(@Value("${app.chat.max-messages-per-user-per-day:30}") int perUserLimit,
                            @Value("${app.chat.max-messages-per-day:300}") int globalLimit) {
        this(perUserLimit, globalLimit, Clock.system(ZoneId.of("Europe/Rome")));
    }

    /** Costruttore per i test: l'orologio si può controllare. */
    ChatUsageLimiter(int perUserLimit, int globalLimit, Clock clock) {
        this.perUserLimit = perUserLimit;
        this.globalLimit = globalLimit;
        this.clock = clock;
        this.day = LocalDate.now(clock);
    }

    public int perUserLimit() {
        return perUserLimit;
    }

    /**
     * Registra un messaggio dell'utente.
     * @return messaggi che restano all'utente oggi, dopo questo
     * @throws TooManyRequestsException se l'utente o l'app hanno esaurito i messaggi di oggi
     */
    public synchronized int tryAcquire(String username) {
        rollDay();
        int used = perUser.getOrDefault(username, 0);
        if (used >= perUserLimit) {
            throw new TooManyRequestsException(
                    "Hai usato tutti i " + perUserLimit + " messaggi di oggi: il chatbot torna disponibile domani.");
        }
        if (global >= globalLimit) {
            throw new TooManyRequestsException(
                    "Il chatbot ha raggiunto il limite giornaliero dell'applicazione: riprova domani.");
        }
        perUser.put(username, used + 1);
        global++;
        return perUserLimit - used - 1;
    }

    public synchronized int remaining(String username) {
        rollDay();
        return Math.max(0, perUserLimit - perUser.getOrDefault(username, 0));
    }

    private void rollDay() {
        LocalDate today = LocalDate.now(clock);
        if (!today.equals(day)) {
            day = today;
            perUser.clear();
            global = 0;
        }
    }
}
