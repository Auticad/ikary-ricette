package com.ikary.multidb.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ikary.multidb.dto.AppUserDto;
import com.ikary.multidb.dto.UserCreateRequest;
import com.ikary.multidb.service.AppUserService;

import jakarta.validation.Valid;

/**
 * Gestione utenti, riservata al ruolo ADMIN dalla regola "/api/admin/**" di SecurityConfig.
 *  - GET  /api/admin/users : elenco (con intestazione X-Data-Source, come le altre letture)
 *  - POST /api/admin/users : nuovo utente; 201, 400 dati non validi, 409 username già usato, 503 primario giù
 */
@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

    private final AppUserService appUserService;

    public AdminUserController(AppUserService appUserService) {
        this.appUserService = appUserService;
    }

    @GetMapping
    public ResponseEntity<List<AppUserDto>> findAll() {
        return OriginResponse.of(appUserService.findAll());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AppUserDto create(@Valid @RequestBody UserCreateRequest request) {
        return appUserService.create(request.username(), request.password(), request.role());
    }
}
