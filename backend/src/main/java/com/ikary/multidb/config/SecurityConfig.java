package com.ikary.multidb.config;

import java.io.IOException;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;
import org.springframework.security.web.csrf.CsrfException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Sicurezza dell'API: login con sessione (cookie JSESSIONID HttpOnly) e protezione CSRF.
 *
 * Flusso visto dal frontend React (stessa origine grazie a Nginx o al proxy di Vite):
 *  1. GET  /api/auth/csrf    -> il backend crea il cookie XSRF-TOKEN (leggibile da JavaScript)
 *  2. POST /api/auth/login   -> form username/password + intestazione X-XSRF-TOKEN; 204 se ok, 401 se no
 *  3. GET  /api/auth/me      -> username e ruolo; rigenera anche il token CSRF (cambia dopo il login)
 *  4. ogni POST/PUT/DELETE   -> intestazione X-XSRF-TOKEN con il valore del cookie
 *  5. POST /api/auth/logout  -> 204, sessione invalidata
 *
 * Regole di accesso (la prima che corrisponde vince, l'ordine conta):
 *  - pubblici     : /api/auth/csrf, POST /api/auth/login, /error
 *  - USER e ADMIN : /api/auth/**, GET /api/recipes/**, /api/chat/** (chatbot)
 *  - solo ADMIN   : /api/admin/** e TUTTO il resto (clienti, dispensa, ingredienti, failover).
 *    "Tutto il resto solo ADMIN" = negato per impostazione predefinita: un endpoint nuovo
 *    non diventa visibile agli utenti USER finché non lo si apre esplicitamente qui.
 */
@Configuration(proxyBeanMethods = false)
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // CORS solo per l'avvio "frontend su altra porta" (vedi CorsConfig); con Nginx/Vite proxy non serve.
                .cors(Customizer.withDefaults())
                // spa(): token nel cookie XSRF-TOKEN, letto da JavaScript e rimandato nell'intestazione X-XSRF-TOKEN.
                .csrf(csrf -> csrf.spa())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/error").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/auth/csrf").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                        .requestMatchers("/api/auth/**").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/recipes", "/api/recipes/**").hasAnyRole("ADMIN", "USER")
                        .requestMatchers("/api/chat", "/api/chat/**").hasAnyRole("ADMIN", "USER")
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .anyRequest().hasRole("ADMIN"))
                .formLogin(form -> form
                        .loginProcessingUrl("/api/auth/login")
                        // Niente redirect (è un'API): solo codici HTTP.
                        .successHandler((request, response, authentication) ->
                                response.setStatus(HttpStatus.NO_CONTENT.value()))
                        .failureHandler(SecurityConfig::onLoginFailure))
                .logout(logout -> logout
                        .logoutUrl("/api/auth/logout")
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler(HttpStatus.NO_CONTENT)))
                // Non salvare in sessione la richiesta respinta (serve solo per i redirect delle pagine HTML).
                .requestCache(cache -> cache.disable())
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, authException) ->
                                SecurityResponses.problem(response, HttpStatus.UNAUTHORIZED,
                                        "Accesso richiesto: effettua il login"))
                        .accessDeniedHandler(accessDeniedHandler()));
        return http.build();
    }

    /**
     * Hash delle password: DelegatingPasswordEncoder usa BCrypt e salva il prefisso "{bcrypt}",
     * così in futuro si può cambiare algoritmo senza invalidare le password già salvate.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    private static AccessDeniedHandler accessDeniedHandler() {
        return (request, response, ex) -> {
            String detail = ex instanceof CsrfException
                    ? "Token CSRF mancante o scaduto: ricarica la pagina e riprova"
                    : "Permessi insufficienti: operazione riservata agli amministratori";
            SecurityResponses.problem(response, HttpStatus.FORBIDDEN, detail);
        };
    }

    private static void onLoginFailure(HttpServletRequest request, HttpServletResponse response,
                                       AuthenticationException ex) throws IOException {
        if (ex instanceof InternalAuthenticationServiceException) {
            // Errore tecnico durante la ricerca dell'utente (es. primario e riserva irraggiungibili).
            SecurityResponses.problem(response, HttpStatus.SERVICE_UNAVAILABLE,
                    "Database non raggiungibile: impossibile verificare le credenziali");
            return;
        }
        // Stesso messaggio per utente inesistente, password errata o account disattivato:
        // non si rivela quali username esistono.
        SecurityResponses.problem(response, HttpStatus.UNAUTHORIZED, "Username o password non validi");
    }
}
