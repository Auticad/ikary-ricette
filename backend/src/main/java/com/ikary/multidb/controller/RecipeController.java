package com.ikary.multidb.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ikary.multidb.dto.RecipeDetailDto;
import com.ikary.multidb.dto.RecipeSummaryDto;
import com.ikary.multidb.service.FailoverReads;

@RestController
@RequestMapping("/api/recipes")
public class RecipeController {

    private final FailoverReads failoverReads;

    public RecipeController(FailoverReads failoverReads) {
        this.failoverReads = failoverReads;
    }

    /** Catalogo completo in ordine alfabetico (card del frontend React). */
    @GetMapping
    public ResponseEntity<List<RecipeSummaryDto>> findAll() {
        return OriginResponse.of(failoverReads.recipes());
    }

    /** Dettaglio ricetta: ingredienti con quantità e passi ("Come si prepara"). */
    @GetMapping("/{id}")
    public ResponseEntity<RecipeDetailDto> getDetail(@PathVariable Long id) {
        return OriginResponse.of(failoverReads.recipe(id));
    }
}
