package com.ikary.multidb.dto;

import java.util.List;

/**
 * Ricetta suggerita in base alla dispensa del cliente.
 *
 * @param canCook            true se non manca nessun ingrediente
 * @param matchedCount       ingredienti della ricetta presenti in dispensa
 * @param requiredCount      ingredienti totali della ricetta
 * @param missingIngredients nomi degli ingredienti mancanti, in ordine alfabetico
 */
public record RecipeSuggestionDto(
        Long recipeId,
        String name,
        String imageUrl,
        boolean canCook,
        int matchedCount,
        int requiredCount,
        List<String> missingIngredients) {
}
