package com.ikary.multidb.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.ikary.multidb.dto.RecipeDetailDto;
import com.ikary.multidb.dto.RecipeDetailDto.IngredientLine;
import com.ikary.multidb.dto.RecipeDetailDto.InstructionLine;
import com.ikary.multidb.dto.RecipeSummaryDto;
import com.ikary.multidb.entity.Course;
import com.ikary.multidb.entity.Difficulty;
import com.ikary.multidb.exception.ApiExceptionHandler;
import com.ikary.multidb.exception.NotFoundException;
import com.ikary.multidb.service.DataOrigin;
import com.ikary.multidb.service.FailoverReads;
import com.ikary.multidb.service.ReadResult;

class RecipeControllerTest {

    private FailoverReads failoverReads;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        failoverReads = mock(FailoverReads.class);
        mockMvc = MockMvcBuilders.standaloneSetup(new RecipeController(failoverReads))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void getRicettaEsistenteRispondeOkConIngredientiEPassi() throws Exception {
        RecipeDetailDto dto = new RecipeDetailDto(5L, "Pancake", null, "Italian", Course.DESSERT, Difficulty.EASY,
                4, 10, 15, 25, 320, new BigDecimal("4.6"),
                List.of(new IngredientLine("burro", "30 g")),
                List.of(new InstructionLine(1, "Mescola gli ingredienti.")));
        when(failoverReads.recipe(5L)).thenReturn(new ReadResult<>(dto, DataOrigin.PRIMARY));

        MockHttpServletResponse response = mockMvc.perform(get("/api/recipes/5")).andReturn().getResponse();
        String body = response.getContentAsString(StandardCharsets.UTF_8);

        assertEquals(200, response.getStatus());
        assertEquals("PRIMARY", response.getHeader("X-Data-Source"));
        assertTrue(body.contains("\"name\":\"Pancake\""));
        assertTrue(body.contains("\"quantity\":\"30 g\""));
        assertTrue(body.contains("\"stepNumber\":1"));
    }

    @Test
    void getCatalogoRispondeOkConListaEOrigine() throws Exception {
        RecipeSummaryDto card = new RecipeSummaryDto(5L, "Pancake", null, "Italian", Course.DESSERT, Difficulty.EASY,
                4, 25, 320, new BigDecimal("4.6"));
        when(failoverReads.recipes()).thenReturn(new ReadResult<>(List.of(card), DataOrigin.RESERVE));

        MockHttpServletResponse response = mockMvc.perform(get("/api/recipes")).andReturn().getResponse();
        String body = response.getContentAsString(StandardCharsets.UTF_8);

        assertEquals(200, response.getStatus());
        assertEquals("RESERVE", response.getHeader("X-Data-Source"));
        assertTrue(body.startsWith("["));
        assertTrue(body.contains("\"name\":\"Pancake\""));
        assertTrue(body.contains("\"totalTimeMinutes\":25"));
    }

    @Test
    void getCatalogoVuotoRispondeListaVuota() throws Exception {
        when(failoverReads.recipes()).thenReturn(new ReadResult<>(List.of(), DataOrigin.PRIMARY));

        MockHttpServletResponse response = mockMvc.perform(get("/api/recipes")).andReturn().getResponse();

        assertEquals(200, response.getStatus());
        assertEquals("[]", response.getContentAsString(StandardCharsets.UTF_8));
    }

    @Test
    void getRicettaInesistenteRispondeNotFound() throws Exception {
        when(failoverReads.recipe(9L)).thenThrow(new NotFoundException("Ricetta 9 non trovata"));

        MockHttpServletResponse response = mockMvc.perform(get("/api/recipes/9")).andReturn().getResponse();

        assertEquals(404, response.getStatus());
    }
}
