package com.ikary.multidb.chat;

import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Normalizzazione del testo comune a filtro di ambito e tool:
 * minuscolo, senza accenti, senza punteggiatura; "radice" = parola senza l'ultima vocale,
 * così singolare e plurale coincidono (uovo/uova -> "uov", zucchina/zucchine -> "zucchin").
 */
final class TextMatching {

    private TextMatching() {
    }

    static String normalize(String text) {
        if (text == null) {
            return "";
        }
        String noAccents = Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return noAccents.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim();
    }

    static List<String> words(String text) {
        String normalized = normalize(text);
        return normalized.isEmpty() ? List.of() : Arrays.asList(normalized.split(" "));
    }

    static String stem(String word) {
        if (word.length() > 3 && "aeiou".indexOf(word.charAt(word.length() - 1)) >= 0) {
            return word.substring(0, word.length() - 1);
        }
        return word;
    }
}
