package com.ikary.multidb.runner;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;

import com.ikary.multidb.entity.Course;
import com.ikary.multidb.entity.Customer;
import com.ikary.multidb.entity.Difficulty;
import com.ikary.multidb.entity.Ingredient;
import com.ikary.multidb.entity.Recipe;
import com.ikary.multidb.entity.RecipeInstruction;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * Carica il catalogo di prova (57 ricette) in UN database, tramite un CatalogStore.
 * DataSeeder la usa due volte: per il primario e per la riserva (stesso catalogo).
 *
 * Il catalogo NON è più scritto in Java: sta in src/main/resources/catalog/recipes.json
 * (nome, foto, dati della card, ingredienti con quantità, passi). Per aggiungere una ricetta
 * basta aggiungere una voce al file e riavviare il backend.
 *
 * Regole di idempotenza (riavvii e database creati da versioni precedenti):
 *  - una ricetta viene inserita SOLO se non esiste già una ricetta con lo stesso nome;
 *  - se esiste già ma non ha foto o tipo di piatto (database di versioni precedenti), si completano solo quelli;
 *  - il cliente demo viene creato solo al primo avvio (tabella recipes vuota).
 *
 * Un'istanza serve per una sola esecuzione di seed() (la cache degli ingredienti è per database).
 *
 * Con la dispensa del cliente demo:
 *  - Spaghetti al pomodoro    -> fattibile
 *  - Cacio e pepe             -> fattibile
 *  - Spaghetti alla carbonara -> manca solo "guanciale"
 */
public class CatalogSeeder {

    private static final Logger log = LoggerFactory.getLogger(CatalogSeeder.class);

    /** Posizione del catalogo nel classpath. */
    static final String CATALOG_RESOURCE = "catalog/recipes.json";

    /**
     * Le foto sono file statici del frontend (frontend/public/images/ricette/), serviti da Nginx
     * o da Vite sulla stessa origine dell'app: nel database si salva il percorso relativo.
     */
    static final String IMAGE_BASE_PATH = "/images/ricette/";

    /** Voce del file JSON: un ingrediente con la quantità in testo libero. */
    record CatalogIngredient(String name, String quantity) {
    }

    /** Voce del file JSON: una ricetta. I nomi dei campi coincidono con le chiavi del JSON. */
    record CatalogRecipe(String name,
                         String image,
                         String cuisine,
                         Course course,
                         Difficulty difficulty,
                         int servings,
                         int prepTimeMinutes,
                         int cookTimeMinutes,
                         Integer caloriesPerServing,
                         BigDecimal rating,
                         List<CatalogIngredient> ingredients,
                         List<String> steps) {

        /** "pancake.jpg" -> "/images/ricette/pancake.jpg"; null se la ricetta non ha foto. */
        String imageUrl() {
            return image == null || image.isBlank() ? null : IMAGE_BASE_PATH + image;
        }
    }

    /** Il file si legge una volta sola: è immutabile e condiviso da primario e riserva. */
    private static List<CatalogRecipe> catalogCache;

    private final CatalogStore store;
    private final String label;

    /** Cache locale: un solo oggetto Ingredient per nome durante il seed. */
    private final Map<String, Ingredient> ingredients = new HashMap<>();

    /** @param label nome del database nei log, es. "primario" o "riserva" */
    public CatalogSeeder(CatalogStore store, String label) {
        this.store = store;
        this.label = label;
    }

    /** Catalogo letto da catalog/recipes.json, nell'ordine del file (determina gli id su un database nuovo). */
    static synchronized List<CatalogRecipe> catalog() {
        if (catalogCache == null) {
            catalogCache = load();
        }
        return catalogCache;
    }

    private static List<CatalogRecipe> load() {
        // Spring Boot 4 usa Jackson 3: package tools.jackson.* (le annotazioni restano com.fasterxml.jackson.annotation).
        JsonMapper mapper = JsonMapper.builder().build();
        try (InputStream in = new ClassPathResource(CATALOG_RESOURCE).getInputStream()) {
            List<CatalogRecipe> recipes = mapper.readValue(in, new TypeReference<List<CatalogRecipe>>() {
            });
            return List.copyOf(recipes);
        } catch (IOException ex) {
            throw new UncheckedIOException("Catalogo ricette non leggibile: " + CATALOG_RESOURCE, ex);
        }
    }

    public void seed() {
        boolean primoAvvio = store.recipeCount() == 0;

        List<Recipe> nuove = new ArrayList<>();
        int fotoCompletate = 0;
        int tipiCompletati = 0;
        for (CatalogRecipe entry : catalog()) {
            if (!store.recipeExists(entry.name())) {
                nuove.add(toRecipe(entry));
                continue;
            }
            if (entry.imageUrl() != null) {
                fotoCompletate += store.fillMissingImageUrl(entry.name(), entry.imageUrl());
            }
            if (entry.course() != null) {
                tipiCompletati += store.fillMissingCourse(entry.name(), entry.course());
            }
        }

        if (fotoCompletate > 0 || tipiCompletati > 0) {
            log.info("DataSeeder [{}]: completate ricette già presenti: {} foto, {} tipi di piatto",
                    label, fotoCompletate, tipiCompletati);
        }
        if (nuove.isEmpty()) {
            log.info("DataSeeder [{}]: ricette del catalogo già presenti, seed saltato", label);
            return;
        }

        store.saveIngredients(ingredients.values());
        store.saveRecipes(nuove);

        // Il cliente demo può esistere già se recipes è stata svuotata a mano:
        // reinserirlo violerebbe uk_customers_email e bloccherebbe l'avvio.
        if (primoAvvio) {
            String demoEmail = "mario.rossi@example.com";
            if (store.customerExists(demoEmail)) {
                log.info("DataSeeder [{}]: cliente demo già presente, non reinserito", label);
            } else {
                Customer mario = new Customer("Mario", "Rossi", demoEmail);
                for (String name : List.of("spaghetti", "uova", "pecorino", "pepe nero",
                        "pomodori pelati", "aglio", "olio extravergine", "sale")) {
                    mario.getPantry().add(ing(name));
                }
                store.saveCustomer(mario);
            }
        }

        log.info("DataSeeder [{}]: aggiunte {} ricette, {} ingredienti coinvolti",
                label, nuove.size(), ingredients.size());
    }

    private Recipe toRecipe(CatalogRecipe entry) {
        Recipe r = new Recipe();
        r.setName(entry.name());
        r.setImageUrl(entry.imageUrl());
        r.setCuisine(entry.cuisine());
        r.setCourse(entry.course());
        r.setDifficulty(entry.difficulty());
        r.setServings(entry.servings());
        r.setPrepTimeMinutes(entry.prepTimeMinutes());
        r.setCookTimeMinutes(entry.cookTimeMinutes());
        r.setCaloriesPerServing(entry.caloriesPerServing());
        r.setRating(entry.rating());
        for (CatalogIngredient line : entry.ingredients()) {
            r.addIngredient(ing(line.name()), line.quantity());
        }
        List<String> steps = entry.steps();
        for (int i = 0; i < steps.size(); i++) {
            r.addInstruction(new RecipeInstruction(i + 1, steps.get(i)));
        }
        return r;
    }

    /**
     * Restituisce l'ingrediente con quel nome: prima dalla cache del seed, poi dal DB
     * (può esistere già), altrimenti ne crea uno nuovo.
     * Così non si viola mai uk_ingredients_name.
     */
    private Ingredient ing(String name) {
        return ingredients.computeIfAbsent(Ingredient.normalize(name),
                normalized -> store.findIngredient(normalized)
                        .orElseGet(() -> new Ingredient(normalized)));
    }
}
