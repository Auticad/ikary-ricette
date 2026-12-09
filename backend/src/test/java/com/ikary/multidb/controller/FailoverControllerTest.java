package com.ikary.multidb.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.ikary.multidb.exception.ApiExceptionHandler;
import com.ikary.multidb.service.PrimaryHealth;

class FailoverControllerTest {

    private PrimaryHealth health;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        health = new PrimaryHealth(10_000);
        mockMvc = MockMvcBuilders.standaloneSetup(new FailoverController(health))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    private static String body(MockHttpServletResponse response) throws Exception {
        return response.getContentAsString(StandardCharsets.UTF_8);
    }

    @Test
    void statoIniziale() throws Exception {
        MockHttpServletResponse response = mockMvc.perform(get("/api/failover")).andReturn().getResponse();

        assertEquals(200, response.getStatus());
        assertTrue(body(response).contains("\"simulated\":false"));
        assertTrue(body(response).contains("\"activeSource\":\"PRIMARY\""));
    }

    @Test
    void simulareIlGuastoPassaLeLettureAllaRiserva() throws Exception {
        MockHttpServletResponse response = mockMvc
                .perform(put("/api/failover/simulation").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"primaryDown\":true}"))
                .andReturn().getResponse();

        assertEquals(200, response.getStatus());
        assertTrue(body(response).contains("\"simulated\":true"));
        assertTrue(body(response).contains("\"primaryAvailable\":false"));
        assertTrue(body(response).contains("\"activeSource\":\"RESERVE\""));
        assertTrue(health.isSimulatedFailure());
    }

    @Test
    void ripristinareIlPrimario() throws Exception {
        health.setSimulatedFailure(true);

        MockHttpServletResponse response = mockMvc
                .perform(put("/api/failover/simulation").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"primaryDown\":false}"))
                .andReturn().getResponse();

        assertEquals(200, response.getStatus());
        assertFalse(health.isSimulatedFailure());
        assertTrue(body(response).contains("\"activeSource\":\"PRIMARY\""));
    }

    @Test
    void corpoSenzaIlCampoRispondeBadRequest() throws Exception {
        MockHttpServletResponse response = mockMvc
                .perform(put("/api/failover/simulation").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andReturn().getResponse();

        assertEquals(400, response.getStatus());
        assertFalse(health.isSimulatedFailure());
    }
}
