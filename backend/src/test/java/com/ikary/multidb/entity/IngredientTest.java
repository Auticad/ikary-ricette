package com.ikary.multidb.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class IngredientTest {

    @Test
    void normalizeTrimsAndLowercases() {
        assertEquals("uova", Ingredient.normalize("  Uova "));
    }

    @Test
    void setNameStoresNormalizedValue() {
        Ingredient i = new Ingredient("Farina 00");
        assertEquals("farina 00", i.getName());
    }
}
