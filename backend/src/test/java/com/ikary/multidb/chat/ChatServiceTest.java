package com.ikary.multidb.chat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.ikary.multidb.dto.ChatReplyDto;
import com.ikary.multidb.exception.ServiceUnavailableException;
import com.ikary.multidb.exception.TooManyRequestsException;

class ChatServiceTest {

    private RecipeAssistant assistant;
    private ChatUsageLimiter limiter;
    private ChatService service;

    @BeforeEach
    void setUp() {
        assistant = mock(RecipeAssistant.class);
        when(assistant.isConfigured()).thenReturn(true);
        limiter = new ChatUsageLimiter(2, 100);
        service = new ChatService(assistant, ChatFixtures.catalog(), limiter);
    }

    @Test
    void senzaChiaveIlChatbotNonEConfigurato() {
        when(assistant.isConfigured()).thenReturn(false);

        assertThrows(ServiceUnavailableException.class, () -> service.ask("mario", "c1", "Come si fa la carbonara?"));
        verify(assistant, never()).answer(anyString(), anyString(), any());
    }

    @Test
    void domandaFuoriTemaRespintaSenzaChiamareIlModelloNeConsumareMessaggi() {
        ChatReplyDto reply = service.ask("mario", "c1", "Che tempo fa domani a Milano?");

        assertTrue(reply.outOfScope());
        assertEquals(ChatService.OUT_OF_SCOPE_ANSWER, reply.answer());
        assertEquals(2, reply.remainingToday());
        verify(assistant, never()).answer(anyString(), anyString(), any());
    }

    @Test
    void domandaDiCucinaVaAlModelloERestituisceLeSchedeCitate() {
        when(assistant.answer(eq("c1"), anyString(), any(RecipeChatTools.class))).thenAnswer(inv -> {
            RecipeChatTools tools = inv.getArgument(2);
            tools.searchRecipes("frittata", null);
            return "Ti consiglio la Frittata di zucchine.";
        });

        ChatReplyDto reply = service.ask("mario", "c1", "Cosa posso fare con le zucchine?");

        assertEquals("Ti consiglio la Frittata di zucchine.", reply.answer());
        assertEquals(1, reply.recipes().size());
        assertEquals(1, reply.remainingToday());
    }

    @Test
    void rifiutoDelModelloVieneMarcatoComeFuoriTema() {
        when(assistant.answer(anyString(), anyString(), any())).thenReturn(SpringAiRecipeAssistant.REFUSAL);

        ChatReplyDto reply = service.ask("mario", "c1", "Ricetta del sushi al salmone?");

        assertTrue(reply.outOfScope());
        assertTrue(reply.recipes().isEmpty());
    }

    @Test
    void finitiIMessaggiDiOggiRisponde429() {
        when(assistant.answer(anyString(), anyString(), any())).thenReturn("ok");
        service.ask("mario", "c1", "Ricette con uova?");
        service.ask("mario", "c1", "Ricette con patate?");

        assertThrows(TooManyRequestsException.class, () -> service.ask("mario", "c1", "Ricette con zucchine?"));
    }

    @Test
    void budgetEsauritoDiventaUnMessaggioChiaro() {
        when(assistant.answer(anyString(), anyString(), any()))
                .thenThrow(new RuntimeException("429: api_key_spend_limit_exceeded"));

        ServiceUnavailableException ex = assertThrows(ServiceUnavailableException.class,
                () -> service.ask("mario", "c1", "Ricette con uova?"));
        assertTrue(ex.getMessage().contains("Budget"));
    }

    @Test
    void nuovaConversazioneCancellaLaMemoria() {
        service.reset("mario:abc");

        verify(assistant).forget("mario:abc");
    }
}
