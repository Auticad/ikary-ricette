package com.ikary.multidb.dto;

import java.math.BigDecimal;

import com.ikary.multidb.entity.Course;
import com.ikary.multidb.entity.Difficulty;
import com.ikary.multidb.entity.Recipe;

/**
 * Card di una ricetta nel catalogo (GET /api/recipes): solo i campi singoli,
 * niente ingredienti né passi (quelli arrivano dal dettaglio GET /api/recipes/{id}).
 *
 * @param totalTimeMinutes preparazione + cottura (calcolato, non salvato su DB)
 */
public record RecipeSummaryDto(
        Long id,
        String name,
        String imageUrl,
        String cuisine,
        Course course,
        Difficulty difficulty,
        Integer servings,
        int totalTimeMinutes,
        Integer caloriesPerServing,
        BigDecimal rating) {

    public static RecipeSummaryDto from(Recipe recipe) {
        return new RecipeSummaryDto(
                recipe.getId(),
                recipe.getName(),
                recipe.getImageUrl(),
                recipe.getCuisine(),
                recipe.getCourse(),
                recipe.getDifficulty(),
                recipe.getServings(),
                recipe.getTotalTimeMinutes(),
                recipe.getCaloriesPerServing(),
                recipe.getRating());
    }
}
