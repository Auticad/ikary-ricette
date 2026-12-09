package com.ikary.multidb.config;

import org.springframework.util.StringUtils;

/**
 * Controllo all'avvio delle credenziali obbligatorie.
 *
 * Nel repository non ci sono password predefinite: arrivano solo dal file .env (generato sul PC da
 * scripts/genera-env.ps1) o da variabili d'ambiente. Se una manca, l'avvio si ferma subito con un
 * messaggio che dice quale variabile impostare, invece di un errore di autenticazione poco chiaro.
 */
public final class RequiredSecret {

    private RequiredSecret() {
    }

    /**
     * Restituisce il valore se è presente, altrimenti blocca l'avvio.
     *
     * @param value    valore letto dalla configurazione (vuoto se la variabile non è impostata)
     * @param variable nome della variabile d'ambiente da indicare nel messaggio
     */
    public static String require(String value, String variable) {
        if (!StringUtils.hasText(value) || value.startsWith("${")) {
            throw new IllegalStateException("Variabile " + variable + " mancante. Crea il file .env con "
                    + "'powershell -ExecutionPolicy Bypass -File .\\scripts\\genera-env.ps1' "
                    + "(vedi README, sezione Sicurezza).");
        }
        return value;
    }

    /** Come {@link #require} ma impone anche la lunghezza ammessa per le password degli account (8-72). */
    public static String requirePassword(String value, String variable) {
        require(value, variable);
        if (value.length() < 8 || value.length() > 72) {
            throw new IllegalStateException("Variabile " + variable + ": la password deve avere da 8 a 72 caratteri.");
        }
        return value;
    }
}
