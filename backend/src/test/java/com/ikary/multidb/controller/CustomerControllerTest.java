package com.ikary.multidb.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.ikary.multidb.entity.Customer;
import com.ikary.multidb.exception.ApiExceptionHandler;
import com.ikary.multidb.exception.ConflictException;
import com.ikary.multidb.exception.NotFoundException;
import com.ikary.multidb.exception.ServiceUnavailableException;
import com.ikary.multidb.dto.IngredientDto;
import com.ikary.multidb.service.CustomerService;
import com.ikary.multidb.service.DataOrigin;
import com.ikary.multidb.service.FailoverReads;
import com.ikary.multidb.service.PantryService;
import com.ikary.multidb.service.PrimaryHealth;
import com.ikary.multidb.service.ReadResult;

/**
 * Test del solo livello web: i service sono simulati, non servono database né contesto Spring completo.
 * Verifica codici HTTP e traduzione delle eccezioni (ApiExceptionHandler).
 */
class CustomerControllerTest {

    private static final String BODY_VALIDO =
            "{\"firstName\":\"Anna\",\"lastName\":\"Verdi\",\"email\":\"anna@example.com\"}";

    private CustomerService customerService;
    private PantryService pantryService;
    private FailoverReads failoverReads;
    private PrimaryHealth primaryHealth;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        customerService = mock(CustomerService.class);
        pantryService = mock(PantryService.class);
        failoverReads = mock(FailoverReads.class);
        primaryHealth = mock(PrimaryHealth.class);
        mockMvc = MockMvcBuilders
                .standaloneSetup(new CustomerController(customerService, pantryService, failoverReads, primaryHealth))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    private static String body(MockHttpServletResponse response) throws Exception {
        return response.getContentAsString(StandardCharsets.UTF_8);
    }

    @Test
    void postClienteValidoRispondeCreated() throws Exception {
        Customer saved = new Customer("Anna", "Verdi", "anna@example.com");
        saved.setId(7L);
        when(customerService.create("Anna", "Verdi", "anna@example.com")).thenReturn(saved);

        MockHttpServletResponse response = mockMvc
                .perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON).content(BODY_VALIDO))
                .andReturn().getResponse();

        assertEquals(201, response.getStatus());
        assertTrue(body(response).contains("\"id\":7"));
    }

    @Test
    void postConEmailDuplicataRispondeConflictConMessaggio() throws Exception {
        when(customerService.create(any(), any(), any()))
                .thenThrow(new ConflictException("Email già registrata: anna@example.com"));

        MockHttpServletResponse response = mockMvc
                .perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON).content(BODY_VALIDO))
                .andReturn().getResponse();

        assertEquals(409, response.getStatus());
        assertTrue(body(response).contains("registrata"));
    }

    @Test
    void postConEmailNonValidaRispondeBadRequestSenzaChiamareIlService() throws Exception {
        String bodyNonValido = "{\"firstName\":\"Anna\",\"lastName\":\"Verdi\",\"email\":\"non-una-email\"}";

        MockHttpServletResponse response = mockMvc
                .perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON).content(bodyNonValido))
                .andReturn().getResponse();

        assertEquals(400, response.getStatus());
        verify(customerService, never()).create(any(), any(), any());
    }

    @Test
    void getDispensaDiClienteInesistenteRispondeNotFound() throws Exception {
        when(failoverReads.pantry(99L)).thenThrow(new NotFoundException("Cliente 99 non trovato"));

        MockHttpServletResponse response = mockMvc.perform(get("/api/customers/99/pantry"))
                .andReturn().getResponse();

        assertEquals(404, response.getStatus());
        assertTrue(body(response).contains("99"));
    }

    @Test
    void getDispensaIndicaNellIntestazioneIlDatabaseCheHaRisposto() throws Exception {
        when(failoverReads.pantry(1L)).thenReturn(
                new ReadResult<>(List.of(new IngredientDto(3L, "sale")), DataOrigin.RESERVE));

        MockHttpServletResponse response = mockMvc.perform(get("/api/customers/1/pantry"))
                .andReturn().getResponse();

        assertEquals(200, response.getStatus());
        assertEquals("RESERVE", response.getHeader("X-Data-Source"));
        assertTrue(body(response).contains("sale"));
    }

    @Test
    void postConPrimarioNonDisponibileRispondeServiceUnavailableSenzaChiamareIlService() throws Exception {
        doThrow(new ServiceUnavailableException("Database principale non disponibile"))
                .when(primaryHealth).requireWritable();

        MockHttpServletResponse response = mockMvc
                .perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON).content(BODY_VALIDO))
                .andReturn().getResponse();

        assertEquals(503, response.getStatus());
        verify(customerService, never()).create(any(), any(), any());
    }

    @Test
    void putDispensaConPrimarioNonDisponibileRispondeServiceUnavailable() throws Exception {
        doThrow(new ServiceUnavailableException("Database principale non disponibile"))
                .when(primaryHealth).requireWritable();

        MockHttpServletResponse response = mockMvc
                .perform(put("/api/customers/1/pantry").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ingredientIds\":[1,2]}"))
                .andReturn().getResponse();

        assertEquals(503, response.getStatus());
        verify(pantryService, never()).replacePantry(any(), any());
    }
}
