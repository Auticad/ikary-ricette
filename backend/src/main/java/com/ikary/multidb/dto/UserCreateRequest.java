package com.ikary.multidb.dto;

import com.ikary.multidb.entity.Role;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Body di POST /api/admin/users.
 * La password ha un massimo di 72 caratteri perché BCrypt ignora i byte oltre il 72°.
 */
public record UserCreateRequest(
        @NotBlank
        @Pattern(regexp = "\\s*[A-Za-z0-9._-]{3,50}\\s*",
                message = "da 3 a 50 caratteri tra lettere, numeri, punto, trattino e underscore")
        String username,

        @NotBlank
        @Size(min = 8, max = 72, message = "deve avere da 8 a 72 caratteri")
        String password,

        @NotNull
        Role role) {

    /** Il toString generato dal record includerebbe la password: va evitato nei log. */
    @Override
    public String toString() {
        return "UserCreateRequest[username=" + username + ", role=" + role + "]";
    }
}
