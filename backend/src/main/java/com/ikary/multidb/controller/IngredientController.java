package com.ikary.multidb.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ikary.multidb.dto.IngredientDto;
import com.ikary.multidb.service.FailoverReads;

@RestController
@RequestMapping("/api/ingredients")
public class IngredientController {

    private final FailoverReads failoverReads;

    public IngredientController(FailoverReads failoverReads) {
        this.failoverReads = failoverReads;
    }

    /** Elenco ingredienti in ordine alfabetico (per le checkbox del frontend). */
    @GetMapping
    public ResponseEntity<List<IngredientDto>> findAll() {
        return OriginResponse.of(failoverReads.ingredients());
    }
}
