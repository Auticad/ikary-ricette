package com.ikary.multidb.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.transaction.CannotCreateTransactionException;

import com.ikary.multidb.entity.AppUser;
import com.ikary.multidb.entity.Role;
import com.ikary.multidb.primary.repository.AppUserRepository;
import com.ikary.multidb.secondary.repository.ReserveAppUserRepository;

class AppUserDetailsServiceTest {

    private AppUserRepository users;
    private ReserveAppUserRepository reserveUsers;
    private PrimaryHealth health;
    private AppUserDetailsService service;

    @BeforeEach
    void setUp() {
        users = mock(AppUserRepository.class);
        reserveUsers = mock(ReserveAppUserRepository.class);
        health = new PrimaryHealth(10_000);
        service = new AppUserDetailsService(users, reserveUsers, health);
    }

    private static boolean hasRole(UserDetails details, String role) {
        return details.getAuthorities().stream().anyMatch(a -> ("ROLE_" + role).equals(a.getAuthority()));
    }

    @Test
    void caricaLUtenteDalPrimarioConIlSuoRuolo() {
        when(users.findByUsername("admin")).thenReturn(Optional.of(new AppUser("admin", "{noop}x", Role.ADMIN)));

        UserDetails details = service.loadUserByUsername(" Admin ");

        assertEquals("admin", details.getUsername());
        assertTrue(hasRole(details, "ADMIN"));
        verify(reserveUsers, never()).findByUsername(any());
    }

    @Test
    void conPrimarioIrraggiungibileUsaLaRiserva() {
        when(users.findByUsername("user")).thenThrow(new CannotCreateTransactionException("primario giù"));
        when(reserveUsers.findByUsername("user")).thenReturn(Optional.of(new AppUser("user", "{noop}x", Role.USER)));

        UserDetails details = service.loadUserByUsername("user");

        assertTrue(hasRole(details, "USER"));
        assertFalse(health.isUsable(), "dopo l'errore di connessione il primario va in attesa (cooldown)");
    }

    @Test
    void conGuastoSimulatoNonInterrogaIlPrimario() {
        health.setSimulatedFailure(true);
        when(reserveUsers.findByUsername("user")).thenReturn(Optional.of(new AppUser("user", "{noop}x", Role.USER)));

        service.loadUserByUsername("user");

        verify(users, never()).findByUsername(any());
    }

    @Test
    void utenteInesistenteLanciaUsernameNotFound() {
        when(users.findByUsername("nessuno")).thenReturn(Optional.empty());

        assertThrows(UsernameNotFoundException.class, () -> service.loadUserByUsername("nessuno"));
    }

    @Test
    void utenteDisattivatoRisultaDisabilitato() {
        AppUser disattivato = new AppUser("ex", "{noop}x", Role.USER);
        disattivato.setEnabled(false);
        when(users.findByUsername("ex")).thenReturn(Optional.of(disattivato));

        assertFalse(service.loadUserByUsername("ex").isEnabled());
    }
}
