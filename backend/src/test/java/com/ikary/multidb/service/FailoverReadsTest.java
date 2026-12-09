package com.ikary.multidb.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.sql.SQLTransientConnectionException;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.CannotCreateTransactionException;

import com.ikary.multidb.dto.IngredientDto;
import com.ikary.multidb.entity.Ingredient;
import com.ikary.multidb.exception.NotFoundException;

/** Il passaggio alla riserva: quando scatta e, soprattutto, quando NON deve scattare. */
class FailoverReadsTest {

    private final AtomicLong now = new AtomicLong(1_000);

    private IngredientService ingredientService;
    private PantryService pantryService;
    private ReserveReadService reserve;
    private PrimaryHealth health;
    private FailoverReads failoverReads;

    @BeforeEach
    void setUp() {
        ingredientService = mock(IngredientService.class);
        pantryService = mock(PantryService.class);
        reserve = mock(ReserveReadService.class);
        health = new PrimaryHealth(10_000, now::get);
        failoverReads = new FailoverReads(health, ingredientService, mock(CustomerService.class),
                pantryService, mock(RecipeSuggestionService.class), mock(RecipeService.class), reserve);
    }

    @Test
    void conPrimarioDisponibileRispondeIlPrimarioSenzaToccareLaRiserva() {
        when(ingredientService.findAllSortedByName()).thenReturn(List.of(new Ingredient("sale")));

        ReadResult<List<IngredientDto>> result = failoverReads.ingredients();

        assertEquals(DataOrigin.PRIMARY, result.origin());
        assertEquals("sale", result.data().get(0).name());
        verifyNoInteractions(reserve);
    }

    @Test
    void conErroreDiConnessioneRispondeLaRiservaESiRiprovaDopoLAttesa() {
        when(ingredientService.findAllSortedByName())
                .thenThrow(new CannotCreateTransactionException("database giù"));
        when(reserve.ingredients()).thenReturn(List.of(new Ingredient("pepe")));

        ReadResult<List<IngredientDto>> first = failoverReads.ingredients();
        ReadResult<List<IngredientDto>> second = failoverReads.ingredients();

        assertEquals(DataOrigin.RESERVE, first.origin());
        assertEquals("pepe", first.data().get(0).name());
        assertEquals(DataOrigin.RESERVE, second.origin());
        // durante l'attesa il primario non viene più interrogato
        verify(ingredientService, times(1)).findAllSortedByName();

        now.addAndGet(10_000);
        failoverReads.ingredients();
        verify(ingredientService, times(2)).findAllSortedByName();
    }

    @Test
    void conGuastoSimulatoRispondeLaRiservaSenzaInterrogareIlPrimario() {
        health.setSimulatedFailure(true);
        when(reserve.ingredients()).thenReturn(List.of(new Ingredient("sale")));

        ReadResult<List<IngredientDto>> result = failoverReads.ingredients();

        assertEquals(DataOrigin.RESERVE, result.origin());
        verifyNoInteractions(ingredientService);
    }

    @Test
    void unErroreDiDominioNonAttivaLaRiserva() {
        when(pantryService.getPantry(9L)).thenThrow(new NotFoundException("Cliente 9 non trovato"));

        assertThrows(NotFoundException.class, () -> failoverReads.pantry(9L));

        verifyNoInteractions(reserve);
        assertTrue(health.isUsable());
    }

    @Test
    void unErroreNonLegatoAllaConnessioneNonAttivaLaRiserva() {
        when(ingredientService.findAllSortedByName()).thenThrow(new IllegalStateException("bug"));

        assertThrows(IllegalStateException.class, () -> failoverReads.ingredients());

        verifyNoInteractions(reserve);
    }

    @Test
    void riconoscePureUnProblemaDiConnessioneNascostoNellaCatenaDelleCause() {
        RuntimeException wrapped = new RuntimeException("errore generico",
                new SQLTransientConnectionException("timeout"));
        when(ingredientService.findAllSortedByName()).thenThrow(wrapped);
        when(reserve.ingredients()).thenReturn(List.of());

        assertEquals(DataOrigin.RESERVE, failoverReads.ingredients().origin());
    }

    @Test
    void seAncheLaRiservaNonRispondeLErroreArrivaAlChiamante() {
        health.setSimulatedFailure(true);
        when(reserve.ingredients()).thenThrow(new CannotCreateTransactionException("riserva giù"));

        assertThrows(CannotCreateTransactionException.class, () -> failoverReads.ingredients());
    }
}
