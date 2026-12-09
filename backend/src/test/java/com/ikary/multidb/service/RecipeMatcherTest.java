package com.ikary.multidb.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.ikary.multidb.dto.RecipeSuggestionDto;
import com.ikary.multidb.entity.Ingredient;
import com.ikary.multidb.entity.Recipe;

class RecipeMatcherTest {

    /** Ricetta con id/nome dati e ingredienti "ing<id>". */
    private static Recipe recipe(long id, String name, long... ingredientIds) {
        Recipe r = new Recipe();
        r.setId(id);
        r.setName(name);
        for (long ingId : ingredientIds) {
            Ingredient i = new Ingredient("ing" + ingId);
            i.setId(ingId);
            r.addIngredient(i, null);
        }
        return r;
    }

    @Test
    void ricettaCompletaCanCookTrue() {
        var r = RecipeMatcher.match(Set.of(1L, 2L), List.of(recipe(10, "Pasta", 1, 2)));
        assertEquals(1, r.size());
        assertTrue(r.get(0).canCook());
        assertEquals(List.of(), r.get(0).missingIngredients());
        assertEquals(2, r.get(0).matchedCount());
        assertEquals(2, r.get(0).requiredCount());
    }

    @Test
    void ricettaParzialeElencaMancanti() {
        var r = RecipeMatcher.match(Set.of(1L), List.of(recipe(10, "Pasta", 1, 3, 2)));
        assertFalse(r.get(0).canCook());
        assertEquals(List.of("ing2", "ing3"), r.get(0).missingIngredients());
    }

    @Test
    void ricettaSenzaCorrispondenzeEsclusa() {
        assertEquals(List.of(), RecipeMatcher.match(Set.of(9L), List.of(recipe(10, "Pasta", 1, 2))));
    }

    @Test
    void dispensaVuotaRestituisceListaVuota() {
        assertEquals(List.of(), RecipeMatcher.match(Set.of(), List.of(recipe(10, "Pasta", 1))));
    }

    @Test
    void ricettaSenzaIngredientiEsclusa() {
        assertEquals(List.of(), RecipeMatcher.match(Set.of(1L), List.of(recipe(10, "Vuota"))));
    }

    @Test
    void ordinamentoMancantiPoiMatchPoiNome() {
        var r = RecipeMatcher.match(Set.of(1L, 2L, 3L), List.of(
                recipe(1, "Zeta", 1, 9),        // 1 mancante, 1 match
                recipe(2, "Beta", 1, 2, 9),     // 1 mancante, 2 match
                recipe(3, "Alfa", 1, 9),        // 1 mancante, 1 match
                recipe(4, "Omega", 1, 2, 3)));  // 0 mancanti
        assertEquals(List.of("Omega", "Beta", "Alfa", "Zeta"),
                r.stream().map(RecipeSuggestionDto::name).toList());
    }
}
