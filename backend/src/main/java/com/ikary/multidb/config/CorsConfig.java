package com.ikary.multidb.config;

import java.util.Arrays;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import com.ikary.multidb.controller.OriginResponse;

/**
 * CORS, usato da SecurityConfig (http.cors).
 *
 * Con il login a sessione il browser deve inviare i cookie anche alle chiamate cross-origin:
 * per questo allowCredentials(true), che NON è compatibile con l'origine "*".
 * Le origini ammesse vanno elencate (proprietà app.cors.allowed-origins, separate da virgola).
 *
 * Nell'uso normale CORS non entra in gioco: in Docker Nginx e in sviluppo il proxy di Vite
 * servono frontend e /api dalla stessa origine. Serve solo se il frontend chiama
 * direttamente http://localhost:8082/api da un'altra porta.
 *
 * Nota: il client storico backend/fetch-ikary (pagina HTML senza login) non funziona più
 * con la sicurezza attiva.
 */
@Configuration(proxyBeanMethods = false)
public class CorsConfig {

    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${app.cors.allowed-origins:http://localhost:5173,http://localhost:3000}") String[] allowedOrigins) {

        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(Arrays.stream(allowedOrigins).map(String::trim).filter(o -> !o.isEmpty()).toList());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Content-Type", "Accept", "X-XSRF-TOKEN"));
        // L'intestazione con il database che ha risposto va esposta, altrimenti il browser non la legge.
        config.setExposedHeaders(List.of(OriginResponse.HEADER));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/**", config);
        return source;
    }
}
