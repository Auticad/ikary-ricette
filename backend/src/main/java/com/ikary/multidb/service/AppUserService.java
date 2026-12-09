package com.ikary.multidb.service;

import java.util.List;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.ikary.multidb.dto.AppUserDto;
import com.ikary.multidb.entity.AppUser;
import com.ikary.multidb.entity.Role;
import com.ikary.multidb.exception.ConflictException;
import com.ikary.multidb.primary.repository.AppUserRepository;
import com.ikary.multidb.secondary.repository.ReserveAppUserRepository;

/**
 * Gestione degli account (solo ADMIN, vedi SecurityConfig).
 *
 * - Elenco: come le altre letture, primario con passaggio alla riserva se non risponde.
 * - Creazione: solo sul primario (503 se non disponibile); subito dopo l'account viene copiato
 *   nella riserva, così il nuovo utente può accedere anche durante un failover.
 *   La copia è "best effort": se la riserva non risponde l'utente resta comunque creato.
 *
 * Nessun @Transactional a livello di classe: ogni repository usa il proprio transaction manager
 * e la copia nella riserva parte solo DOPO il commit sul primario.
 */
@Service
public class AppUserService {

    private static final Logger log = LoggerFactory.getLogger(AppUserService.class);

    private final AppUserRepository users;
    private final ReserveAppUserRepository reserveUsers;
    private final PrimaryHealth health;
    private final PasswordEncoder passwordEncoder;

    public AppUserService(AppUserRepository users,
                          ReserveAppUserRepository reserveUsers,
                          PrimaryHealth health,
                          PasswordEncoder passwordEncoder) {
        this.users = users;
        this.reserveUsers = reserveUsers;
        this.health = health;
        this.passwordEncoder = passwordEncoder;
    }

    /** Username confrontati sempre in minuscolo e senza spazi ai lati. */
    public static String normalize(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }

    public ReadResult<List<AppUserDto>> findAll() {
        return FailoverReads.readWithFallback(health,
                () -> users.findAllByOrderByUsernameAsc().stream().map(AppUserDto::from).toList(),
                () -> reserveUsers.findAllByOrderByUsernameAsc().stream().map(AppUserDto::from).toList());
    }

    /**
     * @throws com.ikary.multidb.exception.ServiceUnavailableException se il primario non è scrivibile (503)
     * @throws ConflictException se lo username esiste già (409)
     */
    public AppUserDto create(String username, String rawPassword, Role role) {
        health.requireWritable();
        String normalized = normalize(username);
        if (users.existsByUsername(normalized)) {
            throw new ConflictException("Username già in uso: " + normalized);
        }
        AppUser saved = users.save(new AppUser(normalized, passwordEncoder.encode(rawPassword), role));
        log.info("Creato utente {} con ruolo {}", saved.getUsername(), saved.getRole());
        copyToReserve(saved);
        return AppUserDto.from(saved);
    }

    private void copyToReserve(AppUser user) {
        try {
            if (!reserveUsers.existsByUsername(user.getUsername())) {
                reserveUsers.save(new AppUser(user.getUsername(), user.getPasswordHash(), user.getRole()));
            }
        } catch (RuntimeException ex) {
            log.warn("Utente {} creato nel primario ma non copiato nella riserva ({})",
                    user.getUsername(), ex.getClass().getSimpleName());
        }
    }
}
