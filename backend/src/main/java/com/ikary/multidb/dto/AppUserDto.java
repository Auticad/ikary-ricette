package com.ikary.multidb.dto;

import java.time.Instant;

import com.ikary.multidb.entity.AppUser;
import com.ikary.multidb.entity.Role;

/** Account restituito dall'API admin. L'hash della password non esce mai dal backend. */
public record AppUserDto(Long id, String username, Role role, boolean enabled, Instant createdAt) {

    public static AppUserDto from(AppUser user) {
        return new AppUserDto(
                user.getId(), user.getUsername(), user.getRole(), user.isEnabled(), user.getCreatedAt());
    }
}
