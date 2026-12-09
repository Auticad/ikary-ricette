package com.ikary.multidb.service;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ikary.multidb.dto.RecipeDetailDto;
import com.ikary.multidb.dto.RecipeSuggestionDto;
import com.ikary.multidb.dto.RecipeSummaryDto;
import com.ikary.multidb.entity.Customer;
import com.ikary.multidb.entity.Ingredient;
import com.ikary.multidb.entity.Recipe;
import com.ikary.multidb.exception.NotFoundException;
import com.ikary.multidb.secondary.repository.ReserveCustomerRepository;
import com.ikary.multidb.secondary.repository.ReserveIngredientRepository;
import com.ikary.multidb.secondary.repository.ReserveRecipeRepository;

/**
 * Letture dalla copia di RISERVA (altro_db). Solo metodi di lettura: la riserva non si scrive mai.
 * La transazione è quella del secondario, indicata per nome (il predefinito è il primario).
 */
@Service
@Transactional(transactionManager = "secondaryTransactionManager", readOnly = true)
public class ReserveReadService {

    private final ReserveCustomerRepository customerRepository;
    private final ReserveIngredientRepository ingredientRepository;
    private final ReserveRecipeRepository recipeRepository;

    public ReserveReadService(ReserveCustomerRepository customerRepository,
                              ReserveIngredientRepository ingredientRepository,
                              ReserveRecipeRepository recipeRepository) {
        this.customerRepository = customerRepository;
        this.ingredientRepository = ingredientRepository;
        this.recipeRepository = recipeRepository;
    }

    public List<Ingredient> ingredients() {
        return ingredientRepository.findAllByOrderByNameAsc();
    }

    public List<Customer> customers() {
        return customerRepository.findAll();
    }

    public List<Ingredient> pantry(Long customerId) {
        return sortedByName(loadCustomer(customerId).getPantry());
    }

    public List<RecipeSuggestionDto> suggestions(Long customerId) {
        Set<Long> pantryIds = pantry(customerId).stream()
                .map(Ingredient::getId)
                .collect(Collectors.toSet());
        return RecipeMatcher.match(pantryIds, recipeRepository.findAllWithIngredients());
    }

    public List<RecipeSuggestionDto> suggestionsForIngredients(Set<Long> ingredientIds) {
        return RecipeMatcher.match(ingredientIds, recipeRepository.findAllWithIngredients());
    }

    public List<RecipeSummaryDto> recipes() {
        return recipeRepository.findAll(Sort.by("name")).stream()
                .map(RecipeSummaryDto::from)
                .toList();
    }

    /** Come nel service del primario, la conversione in DTO avviene dentro la transazione. */
    public RecipeDetailDto recipeDetail(Long id) {
        Recipe recipe = recipeRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Ricetta " + id + " non trovata"));
        return RecipeDetailDto.from(recipe);
    }

    private Customer loadCustomer(Long customerId) {
        return customerRepository.findWithPantryById(customerId)
                .orElseThrow(() -> new NotFoundException("Cliente " + customerId + " non trovato"));
    }

    private static List<Ingredient> sortedByName(Collection<Ingredient> ingredients) {
        return ingredients.stream().sorted(Comparator.comparing(Ingredient::getName)).toList();
    }
}
