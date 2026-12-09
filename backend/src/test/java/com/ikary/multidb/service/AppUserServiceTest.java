package com.ikary.multidb.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.CannotCreateTransactionException;

import com.ikary.multidb.dto.AppUserDto;
import com.ikary.multidb.entity.AppUser;
import com.ikary.multidb.entity.Role;
import com.ikary.multidb.exception.ConflictException;
import com.ikary.multidb.exception.ServiceUnavailableException;
import com.ikary.multidb.primary.repository.AppUserRepository;
import com.ikary.multidb.secondary.repository.ReserveAppUserRepository;

class AppUserServiceTest {

    private AppUserRepository users;
    private ReserveAppUserRepository reserveUsers;
    private PrimaryHealth health;
    private PasswordEncoder encoder;
    private AppUserService service;

    @BeforeEach
    void setUp() {
        users = mock(AppUserRepository.class);
        reserveUsers = mock(ReserveAppUserRepository.class);
        health = new PrimaryHealth(10_000);
        encoder = mock(PasswordEncoder.class);
        service = new AppUserService(users, reserveUsers, health, encoder);

        when(encoder.encode("password123")).thenReturn("{bcrypt}hash");
        when(users.save(any(AppUser.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void creaUtenteConUsernameNormalizzatoEPasswordCifrata() {
        AppUserDto dto = service.create("  Anna ", "password123", Role.USER);

        ArgumentCaptor<AppUser> saved = ArgumentCaptor.forClass(AppUser.class);
        verify(users).save(saved.capture());
        assertEquals("anna", saved.getValue().getUsername());
        assertEquals("{bcrypt}hash", saved.getValue().getPasswordHash());
        assertEquals(Role.USER, dto.role());
    }

    @Test
    void copiaIlNuovoUtenteNellaRiserva() {
        service.create("anna", "password123", Role.ADMIN);

        ArgumentCaptor<AppUser> copy = ArgumentCaptor.forClass(AppUser.class);
        verify(reserveUsers).save(copy.capture());
        assertEquals("anna", copy.getValue().getUsername());
        assertEquals("{bcrypt}hash", copy.getValue().getPasswordHash());
        assertEquals(Role.ADMIN, copy.getValue().getRole());
    }

    @Test
    void riservaNonRaggiungibileNonBloccaLaCreazione() {
        when(reserveUsers.existsByUsername("anna")).thenThrow(new CannotCreateTransactionException("riserva giù"));

        AppUserDto dto = service.create("anna", "password123", Role.USER);

        assertEquals("anna", dto.username());
    }

    @Test
    void usernameDuplicatoRispondeConflitto() {
        when(users.existsByUsername("anna")).thenReturn(true);

        assertThrows(ConflictException.class, () -> service.create("ANNA", "password123", Role.USER));
        verify(users, never()).save(any(AppUser.class));
    }

    @Test
    void conPrimarioNonScrivibileNonSalvaNulla() {
        health.setSimulatedFailure(true);

        assertThrows(ServiceUnavailableException.class, () -> service.create("anna", "password123", Role.USER));
        verify(users, never()).save(any(AppUser.class));
        verify(reserveUsers, never()).save(any(AppUser.class));
    }
}
