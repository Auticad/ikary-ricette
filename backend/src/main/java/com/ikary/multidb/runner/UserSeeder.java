package com.ikary.multidb.runner;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.ikary.multidb.config.RequiredSecret;
import com.ikary.multidb.entity.AppUser;
import com.ikary.multidb.entity.Role;
import com.ikary.multidb.primary.repository.AppUserRepository;
import com.ikary.multidb.secondary.repository.ReserveAppUserRepository;
import com.ikary.multidb.service.AppUserService;

/**
 * All'avvio crea i due account iniziali, nel primario e nella riserva, se non esistono già:
 *  - admin (ruolo ADMIN)
 *  - user  (ruolo USER)
 *
 * Username e password arrivano da application.yml, che li legge da variabili d'ambiente
 * (APP_ADMIN_USERNAME, APP_ADMIN_PASSWORD, APP_USER_USERNAME, APP_USER_PASSWORD) con valori
 * di sviluppo predefiniti. Un account già presente NON viene modificato: cambiare la variabile
 * dopo il primo avvio non cambia la password salvata.
 */
@Component
public class UserSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(UserSeeder.class);

    private record SeedUser(String username, String password, Role role) {
    }

    private final AppUserRepository users;
    private final ReserveAppUserRepository reserveUsers;
    private final PasswordEncoder passwordEncoder;
    private final List<SeedUser> seedUsers;

    public UserSeeder(AppUserRepository users,
                      ReserveAppUserRepository reserveUsers,
                      PasswordEncoder passwordEncoder,
                      @Value("${app.security.admin.username:admin}") String adminUsername,
                      @Value("${app.security.admin.password:}") String adminPassword,
                      @Value("${app.security.user.username:user}") String userUsername,
                      @Value("${app.security.user.password:}") String userPassword) {
        this.users = users;
        this.reserveUsers = reserveUsers;
        this.passwordEncoder = passwordEncoder;
        this.seedUsers = List.of(
                // Nessuna password predefinita: arrivano dal file .env (scripts/genera-env.ps1).
                new SeedUser(adminUsername, RequiredSecret.requirePassword(adminPassword, "APP_ADMIN_PASSWORD"), Role.ADMIN),
                new SeedUser(userUsername, RequiredSecret.requirePassword(userPassword, "APP_USER_PASSWORD"), Role.USER));
    }

    @Override
    public void run(String... args) {
        seed("primario", users::existsByUsername, users::save);

        // Come per il catalogo: se la riserva non risponde l'applicazione parte comunque.
        try {
            seed("riserva", reserveUsers::existsByUsername, reserveUsers::save);
        } catch (RuntimeException ex) {
            log.warn("UserSeeder [riserva]: account non copiati ({})", ex.getMessage());
        }
    }

    private void seed(String label, Predicate<String> exists, Consumer<AppUser> save) {
        for (SeedUser seedUser : seedUsers) {
            String username = AppUserService.normalize(seedUser.username());
            if (exists.test(username)) {
                log.info("UserSeeder [{}]: utente {} già presente", label, username);
                continue;
            }
            save.accept(new AppUser(username, passwordEncoder.encode(seedUser.password()), seedUser.role()));
            log.info("UserSeeder [{}]: creato utente {} ({})", label, username, seedUser.role());
        }
    }
}
