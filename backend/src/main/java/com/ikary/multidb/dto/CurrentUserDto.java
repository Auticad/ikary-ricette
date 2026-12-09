package com.ikary.multidb.dto;

import org.springframework.security.core.Authentication;

import com.ikary.multidb.entity.Role;

/** Utente della sessione corrente (GET /api/auth/me): il frontend decide menu e rotte in base al ruolo. */
public record CurrentUserDto(String username, Role role) {

    public static CurrentUserDto from(Authentication authentication) {
        boolean admin = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
        return new CurrentUserDto(authentication.getName(), admin ? Role.ADMIN : Role.USER);
    }
}
