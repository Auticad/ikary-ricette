package com.ikary.multidb.config;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.ikary.multidb.controller.AdminUserController;
import com.ikary.multidb.controller.AuthController;
import com.ikary.multidb.controller.ChatController;
import com.ikary.multidb.controller.CustomerController;
import com.ikary.multidb.controller.RecipeController;
import com.ikary.multidb.chat.ChatService;
import com.ikary.multidb.dto.AppUserDto;
import com.ikary.multidb.dto.ChatReplyDto;
import com.ikary.multidb.entity.Role;
import com.ikary.multidb.service.AppUserService;
import com.ikary.multidb.service.CustomerService;
import com.ikary.multidb.service.DataOrigin;
import com.ikary.multidb.service.FailoverReads;
import com.ikary.multidb.service.PantryService;
import com.ikary.multidb.service.PrimaryHealth;
import com.ikary.multidb.service.ReadResult;

/**
 * Verifica le regole di SecurityConfig con la vera catena di filtri, senza database:
 * i service sono simulati e gli utenti stanno in memoria (TestUsers).
 *
 * @WebMvcTest non carica le classi @Configuration dell'applicazione: SecurityConfig e CorsConfig
 * vanno importate esplicitamente.
 */
@WebMvcTest(controllers = {
        AuthController.class, AdminUserController.class, RecipeController.class, CustomerController.class,
        ChatController.class})
@Import({SecurityConfig.class, CorsConfig.class, SecurityConfigTest.TestUsers.class})
class SecurityConfigTest {

    private static final String NUOVO_UTENTE =
            "{\"username\":\"anna\",\"password\":\"password123\",\"role\":\"USER\"}";

    @TestConfiguration
    static class TestUsers {
        @Bean
        UserDetailsService testUsers(PasswordEncoder encoder) {
            return new InMemoryUserDetailsManager(
                    User.withUsername("admin").password(encoder.encode("admin-pass")).roles("ADMIN").build(),
                    User.withUsername("mario").password(encoder.encode("user-pass")).roles("USER").build());
        }
    }

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FailoverReads failoverReads;
    @MockitoBean
    private CustomerService customerService;
    @MockitoBean
    private PantryService pantryService;
    @MockitoBean
    private PrimaryHealth primaryHealth;
    @MockitoBean
    private AppUserService appUserService;
    @MockitoBean
    private ChatService chatService;

    // ---------- endpoint pubblici e login ----------

    @Test
    void csrfEPubblicoECreaIlCookie() throws Exception {
        mockMvc.perform(get("/api/auth/csrf"))
                .andExpect(status().isNoContent())
                .andExpect(cookie().exists("XSRF-TOKEN"));
    }

    @Test
    void loginConCredenzialiCorretteRisponde204() throws Exception {
        mockMvc.perform(post("/api/auth/login").with(csrf())
                        .param("username", "admin").param("password", "admin-pass"))
                .andExpect(status().isNoContent());
    }

    @Test
    void loginConPasswordErrataRisponde401ConMessaggio() throws Exception {
        mockMvc.perform(post("/api/auth/login").with(csrf())
                        .param("username", "admin").param("password", "sbagliata"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string(containsString("non validi")));
    }

    @Test
    void loginSenzaTokenCsrfVieneRespinto() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .param("username", "admin").param("password", "admin-pass"))
                .andExpect(status().isForbidden())
                .andExpect(content().string(containsString("CSRF")));
    }

    @Test
    void meRestituisceUsernameERuolo() throws Exception {
        mockMvc.perform(get("/api/auth/me").with(user("mario").roles("USER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("\"username\":\"mario\"")))
                .andExpect(content().string(containsString("\"role\":\"USER\"")));
    }

    @Test
    void logoutRisponde204() throws Exception {
        mockMvc.perform(post("/api/auth/logout").with(csrf()).with(user("mario").roles("USER")))
                .andExpect(status().isNoContent());
    }

    // ---------- anonimo ----------

    @Test
    void anonimoNonVedeLeRicette() throws Exception {
        mockMvc.perform(get("/api/recipes"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string(containsString("login")));
    }

    @Test
    void anonimoNonVedeIlProprioProfilo() throws Exception {
        mockMvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    }

    // ---------- ruolo USER ----------

    @Test
    void userLeggeIlCatalogo() throws Exception {
        when(failoverReads.recipes()).thenReturn(new ReadResult<>(List.of(), DataOrigin.PRIMARY));

        mockMvc.perform(get("/api/recipes").with(user("mario").roles("USER")))
                .andExpect(status().isOk());
    }

    @Test
    void userNonVedeClientiEDispensa() throws Exception {
        mockMvc.perform(get("/api/customers").with(user("mario").roles("USER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/customers/1/pantry").with(user("mario").roles("USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void userNonCreaUtenti() throws Exception {
        mockMvc.perform(post("/api/admin/users").with(csrf()).with(user("mario").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content(NUOVO_UTENTE))
                .andExpect(status().isForbidden())
                .andExpect(content().string(containsString("amministratori")));
        verify(appUserService, never()).create(any(), any(), any());
    }

    // ---------- ruolo ADMIN ----------

    @Test
    void adminCreaUnUtente() throws Exception {
        when(appUserService.create("anna", "password123", Role.USER)).thenReturn(
                new AppUserDto(5L, "anna", Role.USER, true, Instant.parse("2026-12-08T10:00:00Z")));

        mockMvc.perform(post("/api/admin/users").with(csrf()).with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(NUOVO_UTENTE))
                .andExpect(status().isCreated())
                .andExpect(content().string(containsString("\"username\":\"anna\"")))
                .andExpect(content().string(org.hamcrest.Matchers.not(containsString("password"))));
    }

    @Test
    void adminSenzaTokenCsrfNonPuoScrivere() throws Exception {
        mockMvc.perform(post("/api/admin/users").with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(NUOVO_UTENTE))
                .andExpect(status().isForbidden());
        verify(appUserService, never()).create(any(), any(), any());
    }

    @Test
    void adminConPasswordTroppoCortaRiceve400() throws Exception {
        mockMvc.perform(post("/api/admin/users").with(csrf()).with(user("admin").roles("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"anna\",\"password\":\"corta\",\"role\":\"USER\"}"))
                .andExpect(status().isBadRequest());
        verify(appUserService, never()).create(any(), any(), any());
    }

    @Test
    void adminVedeIClienti() throws Exception {
        when(failoverReads.customers()).thenReturn(new ReadResult<>(List.of(), DataOrigin.PRIMARY));

        mockMvc.perform(get("/api/customers").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
    }

    // ---------- chatbot ----------

    @Test
    void anonimoNonUsaIlChatbot() throws Exception {
        mockMvc.perform(post("/api/chat").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"carbonara?\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void userUsaIlChatbot() throws Exception {
        when(chatService.ask(org.mockito.ArgumentMatchers.eq("mario"), any(), org.mockito.ArgumentMatchers.eq("carbonara?")))
                .thenReturn(new ChatReplyDto("Ecco la carbonara", List.of(), false, 29));

        mockMvc.perform(post("/api/chat").with(csrf()).with(user("mario").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"carbonara?\"}"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ecco la carbonara")));
    }

    @Test
    void messaggioTroppoLungoRifiutatoCon400() throws Exception {
        String lungo = "a".repeat(501);
        mockMvc.perform(post("/api/chat").with(csrf()).with(user("mario").roles("USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"" + lungo + "\"}"))
                .andExpect(status().isBadRequest());
        verify(chatService, never()).ask(any(), any(), any());
    }
}
