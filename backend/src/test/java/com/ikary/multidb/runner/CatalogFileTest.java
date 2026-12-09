package com.ikary.multidb.runner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.ikary.multidb.entity.Course;
import com.ikary.multidb.entity.Ingredient;
import com.ikary.multidb.runner.CatalogSeeder.CatalogIngredient;
import com.ikary.multidb.runner.CatalogSeeder.CatalogRecipe;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * Controlli di qualità sul file catalog/recipes.json: chi aggiunge una ricetta a mano
 * scopre subito un nome duplicato, una foto mancante o un ingrediente scritto in modo diverso.
 */
class CatalogFileTest {

    private final List<CatalogRecipe> catalog = CatalogSeeder.catalog();

    @Test
    void ilCatalogoContiene57RicetteConNomiUnici() {
        assertEquals(57, catalog.size());
        Set<String> nomi = new HashSet<>();
        catalog.forEach(r -> assertTrue(nomi.add(r.name()), "nome duplicato: " + r.name()));
    }

    @Test
    void ogniRicettaHaDatiCompleti() {
        for (CatalogRecipe r : catalog) {
            String chi = r.name();
            assertNotNull(r.difficulty(), chi + ": difficoltà mancante");
            assertNotNull(r.course(), chi + ": tipo di piatto mancante");
            assertFalse(r.cuisine() == null || r.cuisine().isBlank(), chi + ": cucina mancante");
            assertTrue(r.servings() > 0, chi + ": porzioni");
            assertTrue(r.prepTimeMinutes() >= 0 && r.cookTimeMinutes() >= 0, chi + ": tempi");
            assertNotNull(r.rating(), chi + ": voto");
            assertTrue(r.rating().compareTo(BigDecimal.ZERO) >= 0 && r.rating().compareTo(new BigDecimal("5.0")) <= 0,
                    chi + ": voto fuori scala 0-5");
            assertTrue(r.ingredients().size() >= 2, chi + ": servono almeno 2 ingredienti");
            assertTrue(r.steps().size() >= 2, chi + ": servono almeno 2 passi");
        }
    }

    /** Ogni voce del filtro del catalogo deve riempire almeno 2 righe della griglia (6 card). */
    @Test
    void ogniTipoDiPiattoHaAlmeno6Ricette() {
        Map<Course, Long> perTipo = catalog.stream()
                .collect(Collectors.groupingBy(CatalogRecipe::course, () -> new EnumMap<>(Course.class), Collectors.counting()));
        for (Course tipo : Course.values()) {
            assertTrue(perTipo.getOrDefault(tipo, 0L) >= 6, tipo + ": solo " + perTipo.getOrDefault(tipo, 0L) + " ricette");
        }
    }

    @Test
    void ogniRicettaHaUnaFotoDistinta() {
        Set<String> foto = new HashSet<>();
        for (CatalogRecipe r : catalog) {
            assertNotNull(r.image(), r.name() + ": foto mancante");
            assertTrue(r.image().matches("[a-z0-9-]+\\.(jpg|png)"), r.name() + ": nome file non valido " + r.image());
            assertTrue(foto.add(r.image()), "foto usata due volte: " + r.image());
            assertEquals("/images/ricette/" + r.image(), r.imageUrl());
        }
    }

    @Test
    void nomiIngredientiGiaNormalizzatiESenzaDuplicatiNellaStessaRicetta() {
        for (CatalogRecipe r : catalog) {
            Set<String> visti = new HashSet<>();
            for (CatalogIngredient i : r.ingredients()) {
                assertEquals(Ingredient.normalize(i.name()), i.name(),
                        r.name() + ": ingrediente non normalizzato '" + i.name() + "'");
                assertTrue(visti.add(i.name()), r.name() + ": ingrediente ripetuto " + i.name());
                assertFalse(i.quantity() == null || i.quantity().isBlank(), r.name() + ": quantità di " + i.name());
            }
        }
    }

    /**
     * Ogni foto deve avere il suo credito (autore e licenza) nel file del frontend.
     * Il test gira solo quando il frontend è presente accanto al backend (non nella build Docker del solo backend).
     */
    @Test
    void ogniFotoHaIlCreditoNelFrontend() throws Exception {
        Path crediti = Path.of("..", "frontend", "public", "images", "ricette", "crediti.json");
        assumeTrue(Files.exists(crediti), "frontend non presente: controllo saltato");

        Map<String, Map<String, Object>> perFile = JsonMapper.builder().build()
                .readValue(Files.readString(crediti), new TypeReference<Map<String, Map<String, Object>>>() {
                });
        for (CatalogRecipe r : catalog) {
            Map<String, Object> credito = perFile.get(r.image());
            assertNotNull(credito, "credito mancante per " + r.image());
            assertFalse(String.valueOf(credito.get("license")).isBlank(), "licenza mancante per " + r.image());
        }
    }
}
