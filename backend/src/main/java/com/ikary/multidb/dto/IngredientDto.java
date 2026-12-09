package com.ikary.multidb.dto;

import com.ikary.multidb.entity.Ingredient;

public record IngredientDto(Long id, String name) {

    public static IngredientDto from(Ingredient ingredient) {
        return new IngredientDto(ingredient.getId(), ingredient.getName());
    }
}
