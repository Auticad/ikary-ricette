package com.ikary.multidb.chat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.ikary.multidb.dto.ChatRecipeDto;
import com.ikary.multidb.service.DataOrigin;
import com.ikary.multidb.service.FailoverReads;
import com.ikary.multidb.service.ReadResult;

class RecipeChatToolsTest {

    private FailoverReads reads;
    private RecipeChatTools tools;

    @BeforeEach
    void setUp() {
        reads = ChatFixtures.catalog();
        tools = new RecipeChatTools(reads);
    }

    @Test
    void cercaPerParolaNelNome() {
        String result = tools.searchRecipes("carbonara", null);

        assertTrue(result.contains("id=1 | Spaghetti alla carbonara"));
        assertFalse(result.contains("Tiramisù"));
    }

    @Test
    void cercaPerTipoDiPiatto() {
        String result = tools.searchRecipes("", "DESSERT");

        assertTrue(result.contains("Tiramisù"));
        assertFalse(result.contains("carbonara"));
    }

    @Test
    void ricercaSenzaRisultatiLoDiceChiaramente() {
        assertTrue(tools.searchRecipes("sushi", null).startsWith("Nessuna ricetta"));
    }

    @Test
    void dettaglioDiRicettaInesistenteNonLanciaEccezioni() {
        assertEquals("Nessuna ricetta con id 99 nel catalogo.", tools.getRecipeDetails(99L));
    }

    @Test
    void dettaglioRiportaIngredientiEPassi() {
        doReturn(new ReadResult<>(ChatFixtures.carbonaraDetail(), DataOrigin.RESERVE)).when(reads).recipe(1L);

        String result = tools.getRecipeDetails(1L);

        assertTrue(result.contains("- guanciale: 100 g"));
        assertTrue(result.contains("2. Unisci le uova fuori dal fuoco."));
    }

    @Test
    void ingredientiAlSingolareTrovanoQuelliAlPlurale() {
        assertTrue(RecipeChatTools.sameIngredient("uova", "uovo"));
        assertTrue(RecipeChatTools.sameIngredient("zucchine", "Zucchina"));
        assertTrue(RecipeChatTools.sameIngredient("pomodori pelati", "pomodoro"));
        assertFalse(RecipeChatTools.sameIngredient("peperoni", "pepe"));
    }

    @Test
    void ricercaPerIngredientiSegnalaQuelliSconosciuti() {
        String result = tools.findRecipesByIngredients(List.of("uovo", "zucchina", "tartufo"));

        assertTrue(result.contains("non presenti nel catalogo: tartufo"));
        assertTrue(result.contains("Frittata di zucchine | mancano: parmigiano"));
    }

    @Test
    void schedeSoloPerLeRicetteCitateNellaRisposta() {
        tools.findRecipesByIngredients(List.of("uova", "zucchine"));

        List<ChatRecipeDto> cards = tools.mentionedRecipes(
                "Con uova e zucchine puoi fare la Frittata di zucchine: ti manca solo il parmigiano.", 6);

        assertEquals(1, cards.size());
        assertEquals("Frittata di zucchine", cards.get(0).name());
    }

    @Test
    void ilVocabolarioContieneLeRadiciDiRicetteEIngredienti() {
        assertTrue(tools.vocabulary().containsAll(List.of("carbonar", "zucchin", "uov", "guancial")));
    }

    @Test
    void leParoleGrammaticaliDeiNomiNonEntranoNelVocabolario() {
        // "Spaghetti alla carbonara": "alla" non deve far passare il filtro a "vado alla partita".
        assertFalse(tools.vocabulary().contains("all"));
    }
}
