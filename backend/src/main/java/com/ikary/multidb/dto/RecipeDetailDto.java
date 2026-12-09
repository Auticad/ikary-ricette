package com.ikary.multidb.dto;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

import com.ikary.multidb.entity.Course;
import com.ikary.multidb.entity.Difficulty;
import com.ikary.multidb.entity.Recipe;

/**
 * Dettaglio completo di una ricetta: dati della card, ingredienti con quantità e passi in ordine.
 *
 * @param totalTimeMinutes preparazione + cottura (calcolato, non salvato su DB)
 */
public record RecipeDetailDto(
        Long id,
        String name,
        String imageUrl,
        String cuisine,
        Course course,
        Difficulty difficulty,
        Integer servings,
        Integer prepTimeMinutes,
        Integer cookTimeMinutes,
        int totalTimeMinutes,
        Integer caloriesPerServing,
        BigDecimal rating,
        List<IngredientLine> ingredients,
        List<InstructionLine> instructions) {

    /** Riga di ingrediente: nome e quantità in testo libero (es. "200 g"). */
    public record IngredientLine(String name, String quantity) {
    }

    /** Passo della ricetta: numero d'ordine (1, 2, 3...) e testo. */
    public record InstructionLine(Integer stepNumber, String instruction) {
    }

    /** Va chiamato dentro una transazione: legge collezioni LAZY. */
    public static RecipeDetailDto from(Recipe recipe) {
        List<IngredientLine> ingredients = recipe.getIngredients().stream()
                .map(ri -> new IngredientLine(ri.getIngredient().getName(), ri.getQuantity()))
                .sorted(Comparator.comparing(IngredientLine::name))
                .toList();

        List<InstructionLine> instructions = recipe.getInstructions().stream()
                .map(step -> new InstructionLine(step.getStepNumber(), step.getInstruction()))
                .sorted(Comparator.comparing(InstructionLine::stepNumber))
                .toList();

        return new RecipeDetailDto(
                recipe.getId(),
                recipe.getName(),
                recipe.getImageUrl(),
                recipe.getCuisine(),
                recipe.getCourse(),
                recipe.getDifficulty(),
                recipe.getServings(),
                recipe.getPrepTimeMinutes(),
                recipe.getCookTimeMinutes(),
                recipe.getTotalTimeMinutes(),
                recipe.getCaloriesPerServing(),
                recipe.getRating(),
                ingredients,
                instructions);
    }
}
