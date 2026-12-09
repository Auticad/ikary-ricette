package com.ikary.multidb.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.ikary.multidb.dto.RecipeSuggestionDto;
import com.ikary.multidb.entity.Customer;
import com.ikary.multidb.entity.Ingredient;
import com.ikary.multidb.entity.Recipe;
import com.ikary.multidb.exception.NotFoundException;
import com.ikary.multidb.secondary.repository.ReserveCustomerRepository;
import com.ikary.multidb.secondary.repository.ReserveIngredientRepository;
import com.ikary.multidb.secondary.repository.ReserveRecipeRepository;

class ReserveReadServiceTest {

    private ReserveCustomerRepository customers;
    private ReserveIngredientRepository ingredients;
    private ReserveRecipeRepository recipes;
    private ReserveReadService service;

    @BeforeEach
    void setUp() {
        customers = mock(ReserveCustomerRepository.class);
        ingredients = mock(ReserveIngredientRepository.class);
        recipes = mock(ReserveRecipeRepository.class);
        service = new ReserveReadService(customers, ingredients, recipes);
    }

    private static Ingredient ingredient(long id, String name) {
        Ingredient i = new Ingredient(name);
        i.setId(id);
        return i;
    }

    private Customer customerWithPantry(Ingredient... pantry) {
        Customer c = new Customer("Anna", "Verdi", "anna@example.com");
        c.setId(1L);
        for (Ingredient i : pantry) {
            c.getPantry().add(i);
        }
        when(customers.findWithPantryById(1L)).thenReturn(Optional.of(c));
        return c;
    }

    @Test
    void ingredientiNellOrdineDelRepository() {
        when(ingredients.findAllByOrderByNameAsc()).thenReturn(List.of(ingredient(1, "aglio"), ingredient(2, "sale")));

        assertEquals(2, service.ingredients().size());
    }

    @Test
    void dispensaOrdinataPerNome() {
        customerWithPantry(ingredient(2, "zucchero"), ingredient(1, "aglio"));

        List<String> names = service.pantry(1L).stream().map(Ingredient::getName).toList();

        assertEquals(List.of("aglio", "zucchero"), names);
    }

    @Test
    void clienteInesistenteLanciaNotFound() {
        when(customers.findWithPantryById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.pantry(99L));
    }

    @Test
    void suggerimentiCalcolatiSullaDispensaDellaRiserva() {
        Ingredient aglio = ingredient(1, "aglio");
        Ingredient sale = ingredient(2, "sale");
        customerWithPantry(aglio);
        Recipe recipe = new Recipe();
        recipe.setId(10L);
        recipe.setName("Pasta");
        recipe.addIngredient(aglio, "1");
        recipe.addIngredient(sale, "q.b.");
        when(recipes.findAllWithIngredients()).thenReturn(List.of(recipe));

        List<RecipeSuggestionDto> result = service.suggestions(1L);

        assertEquals(1, result.size());
        assertEquals(List.of("sale"), result.get(0).missingIngredients());
    }

    @Test
    void ricettaInesistenteLanciaNotFound() {
        when(recipes.findById(9L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.recipeDetail(9L));
    }
}
