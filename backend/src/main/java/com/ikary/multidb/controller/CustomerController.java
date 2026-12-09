package com.ikary.multidb.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ikary.multidb.dto.CustomerCreateRequest;
import com.ikary.multidb.dto.CustomerDto;
import com.ikary.multidb.dto.IngredientDto;
import com.ikary.multidb.dto.PantryUpdateRequest;
import com.ikary.multidb.dto.RecipeSuggestionDto;
import com.ikary.multidb.service.CustomerService;
import com.ikary.multidb.service.FailoverReads;
import com.ikary.multidb.service.PantryService;
import com.ikary.multidb.service.PrimaryHealth;

import jakarta.validation.Valid;

/**
 * Le GET passano da FailoverReads (primario, con riserva in caso di guasto);
 * le scritture (POST, PUT) vanno sempre e solo sul primario e rispondono 503 se non è disponibile.
 */
@RestController
@RequestMapping("/api/customers")
public class CustomerController {

    private final CustomerService customerService;
    private final PantryService pantryService;
    private final FailoverReads failoverReads;
    private final PrimaryHealth primaryHealth;

    public CustomerController(CustomerService customerService,
                              PantryService pantryService,
                              FailoverReads failoverReads,
                              PrimaryHealth primaryHealth) {
        this.customerService = customerService;
        this.pantryService = pantryService;
        this.failoverReads = failoverReads;
        this.primaryHealth = primaryHealth;
    }

    @GetMapping
    public ResponseEntity<List<CustomerDto>> findAll() {
        return OriginResponse.of(failoverReads.customers());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerDto create(@Valid @RequestBody CustomerCreateRequest request) {
        primaryHealth.requireWritable();
        return CustomerDto.from(
                customerService.create(request.firstName(), request.lastName(), request.email()));
    }

    @GetMapping("/{id}/pantry")
    public ResponseEntity<List<IngredientDto>> getPantry(@PathVariable Long id) {
        return OriginResponse.of(failoverReads.pantry(id));
    }

    @PutMapping("/{id}/pantry")
    public List<IngredientDto> replacePantry(@PathVariable Long id,
                                             @Valid @RequestBody PantryUpdateRequest request) {
        primaryHealth.requireWritable();
        return pantryService.replacePantry(id, request.ingredientIds()).stream()
                .map(IngredientDto::from).toList();
    }

    @GetMapping("/{id}/recipe-suggestions")
    public ResponseEntity<List<RecipeSuggestionDto>> recipeSuggestions(@PathVariable Long id) {
        return OriginResponse.of(failoverReads.suggestions(id));
    }
}
