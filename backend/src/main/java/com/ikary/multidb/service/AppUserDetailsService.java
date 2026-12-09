package com.ikary.multidb.service;

import java.util.Optional;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.ikary.multidb.entity.AppUser;
import com.ikary.multidb.primary.repository.AppUserRepository;
import com.ikary.multidb.secondary.repository.ReserveAppUserRepository;

/**
 * Collega Spring Security alla tabella app_users.
 * Al login Spring chiama loadUserByUsername e confronta la password digitata con l'hash
 * tramite il PasswordEncoder (bean in SecurityConfig).
 *
 * La lettura segue la stessa regola di failover dell'API: se il primario non risponde
 * l'utente viene cercato nella riserva, così il login funziona anche durante un guasto.
 */
@Service
public class AppUserDetailsService implements UserDetailsService {

    private final AppUserRepository users;
    private final ReserveAppUserRepository reserveUsers;
    private final PrimaryHealth health;

    public AppUserDetailsService(AppUserRepository users,
                                 ReserveAppUserRepository reserveUsers,
                                 PrimaryHealth health) {
        this.users = users;
        this.reserveUsers = reserveUsers;
        this.health = health;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        String normalized = AppUserService.normalize(username);
        Optional<AppUser> found = FailoverReads.readWithFallback(health,
                () -> users.findByUsername(normalized),
                () -> reserveUsers.findByUsername(normalized)).data();

        // Messaggio generico: Spring lo trasforma comunque in "credenziali non valide"
        // per non rivelare quali username esistono.
        AppUser user = found.orElseThrow(() -> new UsernameNotFoundException("Utente non trovato"));

        return User.withUsername(user.getUsername())
                .password(user.getPasswordHash())
                .roles(user.getRole().name())
                .disabled(!user.isEnabled())
                .build();
    }
}
