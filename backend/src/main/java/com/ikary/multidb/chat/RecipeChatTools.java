package com.ikary.multidb.chat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

import com.ikary.multidb.dto.ChatRecipeDto;
import com.ikary.multidb.dto.IngredientDto;
import com.ikary.multidb.dto.RecipeDetailDto;
import com.ikary.multidb.dto.RecipeSuggestionDto;
import com.ikary.multidb.dto.RecipeSummaryDto;
import com.ikary.multidb.entity.Course;
import com.ikary.multidb.exception.NotFoundException;
import com.ikary.multidb.service.FailoverReads;

/**
 * Gli UNICI dati a cui il modello può accedere: quattro funzioni ("tool") che leggono il catalogo.
 * Il modello decide quando chiamarle; Spring AI esegue la chiamata e gli restituisce il testo.
 *
 * - Tutte le letture passano da FailoverReads: il chatbot funziona anche con il primario giù.
 * - Un'istanza per messaggio: tiene traccia delle ricette restituite al modello, così la risposta
 *   può mostrare le schede delle ricette citate (mentionedRecipes).
 * - Le risposte sono testo compatto, non JSON: meno token = meno costo.
 */
public class RecipeChatTools {

    static final int MAX_RESULTS = 8;

    private final FailoverReads reads;
    private final Map<Long, RecipeSummaryDto> catalog;
    private final List<IngredientDto> ingredients;
    private final Set<Long> returnedToModel = Collections.synchronizedSet(new LinkedHashSet<>());

    public RecipeChatTools(FailoverReads reads) {
        this.reads = reads;
        this.catalog = reads.recipes().data().stream()
                .collect(Collectors.toMap(RecipeSummaryDto::id, r -> r, (a, b) -> a, LinkedHashMap::new));
        this.ingredients = reads.ingredients().data();
    }

    /** Radici delle parole di nomi di ricette e ingredienti: il vocabolario del filtro di ambito. */
    public Set<String> vocabulary() {
        Set<String> stems = new HashSet<>();
        catalog.values().forEach(r -> TextMatching.words(r.name()).forEach(w -> addStem(stems, w)));
        ingredients.forEach(i -> TextMatching.words(i.name()).forEach(w -> addStem(stems, w)));
        return stems;
    }

    /** Parole grammaticali che compaiono nei nomi delle ricette ma non dicono nulla sul tema. */
    static final Set<String> STOPWORDS = Set.of(
            "alla", "alle", "allo", "agli", "della", "delle", "dello", "degli", "nella", "nelle",
            "sulla", "sulle", "dalla", "dalle", "come", "senza");

    private static void addStem(Set<String> stems, String word) {
        // Le parole corte ("al", "con", "e") e quelle grammaticali non dicono nulla sul tema del messaggio.
        if (word.length() >= 4 && !STOPWORDS.contains(word)) {
            stems.add(TextMatching.stem(word));
        }
    }

    // ------------------------------------------------------------------ tool

    @Tool(description = "Cerca ricette nel catalogo dell'app per parola contenuta nel nome (es. 'risotto', "
            + "'pomodoro') e/o per tipo di piatto. Restituisce al massimo 8 ricette con id, nome, tipo, "
            + "difficoltà, tempo totale e calorie a porzione. Usalo per sapere quali ricette esistono.")
    public String searchRecipes(
            @ToolParam(description = "Parola da cercare nel nome; stringa vuota per non filtrare per nome",
                    required = false) String keyword,
            @ToolParam(description = "Tipo di piatto: ANTIPASTO, PRIMO, SECONDO, CONTORNO, DESSERT o "
                    + "LIEVITATO (pizze e focacce); vuoto per tutti i tipi", required = false) String course) {

        Course wanted = parseCourse(course);
        String key = TextMatching.normalize(keyword);
        List<RecipeSummaryDto> found = catalog.values().stream()
                .filter(r -> wanted == null || wanted == r.course())
                .filter(r -> key.isEmpty() || TextMatching.normalize(r.name()).contains(key)
                        || matchesStem(r.name(), key))
                .toList();
        if (found.isEmpty()) {
            return "Nessuna ricetta del catalogo corrisponde alla ricerca.";
        }
        StringBuilder out = new StringBuilder("Ricette trovate: " + found.size()
                + (found.size() > MAX_RESULTS ? " (mostrate le prime " + MAX_RESULTS + ")" : "") + "\n");
        found.stream().limit(MAX_RESULTS).forEach(r -> {
            returnedToModel.add(r.id());
            out.append(summaryLine(r)).append('\n');
        });
        return out.toString();
    }

    @Tool(description = "Dettaglio di una ricetta del catalogo: ingredienti con quantità e passi di preparazione. "
            + "Richiede l'id restituito da searchRecipes o findRecipesByIngredients.")
    public String getRecipeDetails(@ToolParam(description = "id numerico della ricetta") long recipeId) {
        RecipeDetailDto r;
        try {
            r = reads.recipe(recipeId).data();
        } catch (NotFoundException ex) {
            return "Nessuna ricetta con id " + recipeId + " nel catalogo.";
        }
        returnedToModel.add(r.id());
        StringBuilder out = new StringBuilder();
        out.append(r.name()).append(" (").append(courseLabel(r.course())).append(", ")
                .append(r.difficulty()).append(", ").append(r.servings()).append(" porzioni, ")
                .append(r.prepTimeMinutes()).append(" min preparazione + ")
                .append(r.cookTimeMinutes()).append(" min cottura");
        if (r.caloriesPerServing() != null) {
            out.append(", ").append(r.caloriesPerServing()).append(" kcal a porzione");
        }
        out.append(")\nIngredienti:\n");
        r.ingredients().forEach(i -> out.append("- ").append(i.name())
                .append(i.quantity() == null ? "" : ": " + i.quantity()).append('\n'));
        out.append("Preparazione:\n");
        r.instructions().forEach(s -> out.append(s.stepNumber()).append(". ").append(s.instruction()).append('\n'));
        return out.toString();
    }

    @Tool(description = "Trova le ricette del catalogo che si possono preparare con gli ingredienti indicati. "
            + "Per ogni ricetta indica gli ingredienti che mancano; segnala gli ingredienti non presenti nel catalogo.")
    public String findRecipesByIngredients(
            @ToolParam(description = "Nomi degli ingredienti disponibili, in italiano, es. [\"uova\", \"zucchine\"]")
            List<String> availableIngredients) {

        Set<Long> ids = new LinkedHashSet<>();
        List<String> unknown = new ArrayList<>();
        for (String name : availableIngredients == null ? List.<String>of() : availableIngredients) {
            List<IngredientDto> hits = ingredients.stream().filter(i -> sameIngredient(i.name(), name)).toList();
            if (hits.isEmpty()) {
                unknown.add(name);
            }
            hits.forEach(i -> ids.add(i.id()));
        }
        StringBuilder out = new StringBuilder();
        if (!unknown.isEmpty()) {
            out.append("Ingredienti non presenti nel catalogo: ").append(String.join(", ", unknown)).append('\n');
        }
        if (ids.isEmpty()) {
            return out.append("Nessuna ricetta del catalogo usa gli ingredienti indicati.").toString();
        }
        List<RecipeSuggestionDto> suggestions = reads.suggestionsForIngredients(ids).data();
        if (suggestions.isEmpty()) {
            return out.append("Nessuna ricetta del catalogo usa gli ingredienti indicati.").toString();
        }
        out.append("Ricette (prima quelle con meno ingredienti mancanti):\n");
        suggestions.stream().limit(MAX_RESULTS).forEach(s -> {
            returnedToModel.add(s.recipeId());
            out.append("id=").append(s.recipeId()).append(" | ").append(s.name()).append(" | ")
                    .append(s.canCook() ? "si può preparare subito"
                            : "mancano: " + String.join(", ", s.missingIngredients()))
                    .append('\n');
        });
        return out.toString();
    }

    @Tool(description = "Elenco completo dei nomi degli ingredienti presenti nel catalogo, in ordine alfabetico.")
    public String listIngredients() {
        return ingredients.stream().map(IngredientDto::name).collect(Collectors.joining(", "));
    }

    // ------------------------------------------------------------------ schede per il frontend

    /**
     * Ricette restituite dai tool e citate per nome nella risposta del modello,
     * nell'ordine in cui compaiono nel testo: il frontend le mostra come schede cliccabili.
     */
    public List<ChatRecipeDto> mentionedRecipes(String answer, int max) {
        String text = TextMatching.normalize(answer);
        List<Long> candidates;
        synchronized (returnedToModel) {
            candidates = new ArrayList<>(returnedToModel);
        }
        return candidates.stream()
                .map(catalog::get)
                .filter(r -> r != null)
                .filter(r -> text.contains(TextMatching.normalize(r.name())))
                .sorted((a, b) -> Integer.compare(text.indexOf(TextMatching.normalize(a.name())),
                        text.indexOf(TextMatching.normalize(b.name()))))
                .limit(max)
                .map(r -> new ChatRecipeDto(r.id(), r.name(), r.imageUrl(), r.course()))
                .toList();
    }

    // ------------------------------------------------------------------ supporto

    private static String summaryLine(RecipeSummaryDto r) {
        return "id=" + r.id() + " | " + r.name() + " | " + courseLabel(r.course()) + " | " + r.difficulty()
                + " | " + r.totalTimeMinutes() + " min"
                + (r.caloriesPerServing() == null ? "" : " | " + r.caloriesPerServing() + " kcal");
    }

    private static String courseLabel(Course course) {
        return course == null ? "tipo non indicato" : course.name().toLowerCase(Locale.ROOT);
    }

    static Course parseCourse(String value) {
        String v = TextMatching.normalize(value).toUpperCase(Locale.ROOT);
        if (v.isEmpty()) {
            return null;
        }
        for (Course c : Course.values()) {
            if (c.name().equals(v)) {
                return c;
            }
        }
        return null;
    }

    /** "uovo" = "uova", "pomodoro" = "pomodori" e "pomodori pelati" (confronto sulla prima parola). */
    static boolean sameIngredient(String catalogName, String userName) {
        List<String> catalogWords = TextMatching.words(catalogName);
        List<String> userWords = TextMatching.words(userName);
        if (catalogWords.isEmpty() || userWords.isEmpty()) {
            return false;
        }
        if (TextMatching.normalize(catalogName).equals(TextMatching.normalize(userName))) {
            return true;
        }
        return TextMatching.stem(catalogWords.get(0)).equals(TextMatching.stem(userWords.get(0)));
    }

    private static boolean matchesStem(String recipeName, String key) {
        Set<String> nameStems = TextMatching.words(recipeName).stream().map(TextMatching::stem)
                .collect(Collectors.toSet());
        return TextMatching.words(key).stream().map(TextMatching::stem).allMatch(nameStems::contains);
    }
}
