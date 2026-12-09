package com.ikary.multidb.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ikary.multidb.dto.RecipeDetailDto;
import com.ikary.multidb.entity.Difficulty;
import com.ikary.multidb.entity.Ingredient;
import com.ikary.multidb.entity.Recipe;
import com.ikary.multidb.entity.RecipeInstruction;
import com.ikary.multidb.exception.NotFoundException;
import com.ikary.multidb.primary.repository.RecipeRepository;

@ExtendWith(MockitoExtension.class)
class RecipeServiceTest {

    @Mock
    private RecipeRepository recipeRepository;

    @InjectMocks
    private RecipeService service;

    @Test
    void getDetailMappaCampiIngredientiOrdinatiEPassiOrdinati() {
        Recipe recipe = new Recipe();
        recipe.setId(5L);
        recipe.setName("Pancake");
        recipe.setCuisine("Italian");
        recipe.setDifficulty(Difficulty.EASY);
        recipe.setServings(4);
        recipe.setPrepTimeMinutes(10);
        recipe.setCookTimeMinutes(15);
        recipe.setCaloriesPerServing(320);
        recipe.setRating(new BigDecimal("4.6"));
        recipe.addIngredient(new Ingredient("uova"), "2");
        recipe.addIngredient(new Ingredient("burro"), "30 g");
        recipe.addInstruction(new RecipeInstruction(2, "Cuoci in padella."));
        recipe.addInstruction(new RecipeInstruction(1, "Mescola gli ingredienti."));
        when(recipeRepository.findById(5L)).thenReturn(Optional.of(recipe));

        RecipeDetailDto dto = service.getDetail(5L);

        assertEquals("Pancake", dto.name());
        assertEquals(Difficulty.EASY, dto.difficulty());
        assertEquals(25, dto.totalTimeMinutes());
        assertEquals(List.of("burro", "uova"),
                dto.ingredients().stream().map(RecipeDetailDto.IngredientLine::name).toList());
        assertEquals("30 g", dto.ingredients().get(0).quantity());
        assertEquals(List.of(1, 2),
                dto.instructions().stream().map(RecipeDetailDto.InstructionLine::stepNumber).toList());
    }

    @Test
    void getDetailRicettaInesistenteLanciaNotFound() {
        when(recipeRepository.findById(9L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class, () -> service.getDetail(9L));

        assertEquals("Ricetta 9 non trovata", ex.getMessage());
    }
}
