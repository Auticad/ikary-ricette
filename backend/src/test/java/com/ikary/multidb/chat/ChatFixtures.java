package com.ikary.multidb.chat;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;

import com.ikary.multidb.dto.IngredientDto;
import com.ikary.multidb.dto.RecipeDetailDto;
import com.ikary.multidb.dto.RecipeSuggestionDto;
import com.ikary.multidb.dto.RecipeSummaryDto;
import com.ikary.multidb.entity.Course;
import com.ikary.multidb.entity.Difficulty;
import com.ikary.multidb.exception.NotFoundException;
import com.ikary.multidb.service.DataOrigin;
import com.ikary.multidb.service.FailoverReads;
import com.ikary.multidb.service.ReadResult;

/** Mini catalogo in memoria per i test del chatbot (nessun database, nessuna chiamata a OpenAI). */
final class ChatFixtures {

    private ChatFixtures() {
    }

    static RecipeSummaryDto summary(long id, String name, Course course) {
        return new RecipeSummaryDto(id, name, "/images/ricette/" + id + ".jpg", "Italian", course,
                Difficulty.EASY, 2, 20, 400, new BigDecimal("4.5"));
    }

    static FailoverReads catalog() {
        FailoverReads reads = mock(FailoverReads.class);
        when(reads.recipes()).thenReturn(new ReadResult<>(List.of(
                summary(1L, "Spaghetti alla carbonara", Course.PRIMO),
                summary(2L, "Frittata di zucchine", Course.SECONDO),
                summary(3L, "Tiramisù", Course.DESSERT),
                summary(4L, "Patate al forno", Course.CONTORNO)), DataOrigin.PRIMARY));
        when(reads.ingredients()).thenReturn(new ReadResult<>(List.of(
                new IngredientDto(10L, "uova"), new IngredientDto(11L, "zucchine"),
                new IngredientDto(12L, "guanciale"), new IngredientDto(13L, "pomodori pelati"),
                new IngredientDto(14L, "patate")), DataOrigin.PRIMARY));
        when(reads.suggestionsForIngredients(anySet())).thenReturn(new ReadResult<>(List.of(
                new RecipeSuggestionDto(2L, "Frittata di zucchine", null, false, 2, 6, List.of("parmigiano")),
                new RecipeSuggestionDto(1L, "Spaghetti alla carbonara", null, false, 1, 5,
                        List.of("guanciale", "pecorino"))), DataOrigin.PRIMARY));
        when(reads.recipe(anyLong())).thenThrow(new NotFoundException("Ricetta non trovata"));
        return reads;
    }

    static RecipeDetailDto carbonaraDetail() {
        return new RecipeDetailDto(1L, "Spaghetti alla carbonara", null, "Italian", Course.PRIMO,
                Difficulty.MEDIUM, 2, 10, 12, 22, 680, new BigDecimal("4.8"),
                List.of(new RecipeDetailDto.IngredientLine("guanciale", "100 g"),
                        new RecipeDetailDto.IngredientLine("uova", "3 tuorli")),
                List.of(new RecipeDetailDto.InstructionLine(1, "Rosola il guanciale."),
                        new RecipeDetailDto.InstructionLine(2, "Unisci le uova fuori dal fuoco.")));
    }
}
