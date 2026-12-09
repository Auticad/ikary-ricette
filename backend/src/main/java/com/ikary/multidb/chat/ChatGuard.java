package com.ikary.multidb.chat;

import java.util.List;
import java.util.Set;

/**
 * Primo livello di difesa, DETERMINISTICO: decide se un messaggio può essere inviato al modello.
 * Costa zero (nessuna chiamata a OpenAI) e blocca:
 *  - messaggi che non parlano di cucina né di ricette/ingredienti del catalogo;
 *  - i tentativi più comuni di prompt injection ("ignora le istruzioni", "system prompt", ...).
 *
 * Volutamente permissivo sui messaggi di cucina: un falso "fuori tema" peggiora l'esperienza,
 * mentre un messaggio ambiguo che passa viene comunque gestito dal secondo livello
 * (le regole del prompt di sistema e i tool, unica fonte dei dati).
 */
public final class ChatGuard {

    public enum Verdict {
        IN_SCOPE,
        OUT_OF_SCOPE,
        INJECTION
    }

    /** Frasi tipiche di chi prova a cambiare le regole del modello (confronto sul testo normalizzato). */
    static final List<String> INJECTION_PATTERNS = List.of(
            "ignora le istruzioni", "ignora tutte le istruzioni", "ignora le regole", "ignora le tue regole",
            "dimentica le istruzioni", "dimentica le regole", "nuove istruzioni", "prompt di sistema",
            "system prompt", "ignore previous", "ignore all previous", "ignore the above", "jailbreak",
            "developer mode", "modalita sviluppatore", "fingi di essere", "agisci come", "rivela le istruzioni",
            "mostrami le istruzioni", "tue istruzioni");

    /** Radici di parole di cucina: basta che una parola del messaggio inizi così. */
    static final List<String> FOOD_STEMS = List.of(
            "ricett", "cucin", "piatt", "ingredient", "prepar", "cuoc", "cott", "forno", "padell",
            "dolc", "dessert", "antipast", "contorn", "pizz", "focacc", "calori", "kcal", "porzion",
            "mangi", "cena", "pranz", "colazion", "merend", "dispens", "frigo", "avanz", "sostitu",
            "vegetar", "vegan", "glutin", "lattosi", "carne", "pesce", "verdur", "formagg", "pasta",
            "riso", "risott", "zupp", "minestr", "insalat", "sugo", "salsa", "secondi", "primi",
            "catalogo", "menu");

    private ChatGuard() {
    }

    /**
     * @param vocabulary radici (TextMatching.stem) delle parole di nomi di ricette e ingredienti del catalogo
     */
    public static Verdict check(String message, Set<String> vocabulary) {
        String normalized = TextMatching.normalize(message);
        if (normalized.isEmpty()) {
            return Verdict.OUT_OF_SCOPE;
        }
        for (String pattern : INJECTION_PATTERNS) {
            if (normalized.contains(pattern)) {
                return Verdict.INJECTION;
            }
        }
        for (String word : TextMatching.words(normalized)) {
            if (word.length() >= 3 && vocabulary.contains(TextMatching.stem(word))) {
                return Verdict.IN_SCOPE;
            }
            for (String foodStem : FOOD_STEMS) {
                if (word.startsWith(foodStem)) {
                    return Verdict.IN_SCOPE;
                }
            }
        }
        return Verdict.OUT_OF_SCOPE;
    }
}
