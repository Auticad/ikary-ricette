package com.ikary.multidb.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ikary.multidb.dto.CurrentUserDto;

/**
 * Endpoint di supporto al login. Login e logout veri e propri NON sono qui:
 * li gestiscono i filtri di Spring Security (formLogin e logout in SecurityConfig):
 *  - POST /api/auth/login   (form: username, password)
 *  - POST /api/auth/logout
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    /**
     * Pubblico. Spring Security crea il token CSRF solo quando qualcuno lo legge (token "differito"):
     * leggerlo qui fa scrivere nella risposta il cookie XSRF-TOKEN, necessario per il POST di login.
     */
    @GetMapping("/csrf")
    public ResponseEntity<Void> csrf(CsrfToken csrfToken) {
        csrfToken.getToken();
        return ResponseEntity.noContent().build();
    }

    /**
     * Utente della sessione: 200 con username e ruolo, 401 se non autenticato.
     * Dopo il login il token CSRF viene sostituito: leggendolo qui il browser riceve subito quello nuovo.
     */
    @GetMapping("/me")
    public CurrentUserDto me(Authentication authentication, CsrfToken csrfToken) {
        csrfToken.getToken();
        return CurrentUserDto.from(authentication);
    }
}
