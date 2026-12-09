package com.ikary.multidb.service;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ikary.multidb.dto.RecipeSuggestionDto;
import com.ikary.multidb.entity.Ingredient;
import com.ikary.multidb.primary.repository.RecipeRepository;


/** Ricette suggerite in base alla dispensa del cliente. */
@Service
@Transactional(readOnly = true)
public class RecipeSuggestionService {

    private final PantryService pantryService;
    private final RecipeRepository recipeRepository;

    public RecipeSuggestionService(PantryService pantryService, RecipeRepository recipeRepository) {
        this.pantryService = pantryService;
        this.recipeRepository = recipeRepository;
    }

    /** @throws com.ikary.multidb.exception.NotFoundException se il cliente non esiste */
    public List<RecipeSuggestionDto> suggestFor(Long customerId) {
        Set<Long> pantryIds = pantryService.getPantry(customerId).stream()
                .map(Ingredient::getId)
                .collect(Collectors.toSet());
        return RecipeMatcher.match(pantryIds, recipeRepository.findAllWithIngredients());
    }

    /** Come suggestFor, ma con un elenco di ingredienti qualsiasi (usato dal chatbot). */
    public List<RecipeSuggestionDto> suggestForIngredients(Set<Long> ingredientIds) {
        return RecipeMatcher.match(ingredientIds, recipeRepository.findAllWithIngredients());
    }
}
