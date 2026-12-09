package com.ikary.multidb.service;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import com.ikary.multidb.dto.RecipeSuggestionDto;
import com.ikary.multidb.entity.Ingredient;
import com.ikary.multidb.entity.Recipe;
import com.ikary.multidb.entity.RecipeIngredient;

/**
 * Confronta la dispensa del cliente con gli ingredienti delle ricette.
 * Classe pura (niente Spring, niente DB): si testa con semplici oggetti in memoria.
 */
public final class RecipeMatcher {

    /** Prima le ricette con meno mancanti, poi con più ingredienti presenti, poi per nome. */
    private static final Comparator<RecipeSuggestionDto> ORDER =
            Comparator.<RecipeSuggestionDto>comparingInt(s -> s.missingIngredients().size())
                    .thenComparing(Comparator.comparingInt(RecipeSuggestionDto::matchedCount).reversed())
                    .thenComparing(RecipeSuggestionDto::name);

    private RecipeMatcher() {
    }

    /**
     * @param pantryIngredientIds id degli ingredienti che il cliente ha in casa
     * @param recipes             ricette con i loro ingredienti già caricati
     * @return ricette con almeno un ingrediente in comune, ordinate (vedi ORDER)
     */
    public static List<RecipeSuggestionDto> match(Set<Long> pantryIngredientIds, Collection<Recipe> recipes) {
        return recipes.stream()
                .map(recipe -> toSuggestion(recipe, pantryIngredientIds))
                .filter(s -> s.matchedCount() > 0)
                .sorted(ORDER)
                .toList();
    }

    private static RecipeSuggestionDto toSuggestion(Recipe recipe, Set<Long> pantryIngredientIds) {
        List<Ingredient> required = recipe.getIngredients().stream()
                .map(RecipeIngredient::getIngredient)
                .toList();

        List<String> missing = required.stream()
                .filter(i -> !pantryIngredientIds.contains(i.getId()))
                .map(Ingredient::getName)
                .sorted()
                .toList();

        int matched = required.size() - missing.size();

        return new RecipeSuggestionDto(
                recipe.getId(),
                recipe.getName(),
                recipe.getImageUrl(),
                missing.isEmpty(),
                matched,
                required.size(),
                missing);
    }
}
