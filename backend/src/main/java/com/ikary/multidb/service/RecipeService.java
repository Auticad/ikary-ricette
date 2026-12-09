package com.ikary.multidb.service;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ikary.multidb.dto.RecipeDetailDto;
import com.ikary.multidb.dto.RecipeSummaryDto;
import com.ikary.multidb.entity.Recipe;
import com.ikary.multidb.exception.NotFoundException;
import com.ikary.multidb.primary.repository.RecipeRepository;


/** Dettaglio di una singola ricetta (ingredienti con quantità e passi). */
@Service
@Transactional(readOnly = true)
public class RecipeService {

    private final RecipeRepository recipeRepository;

    public RecipeService(RecipeRepository recipeRepository) {
        this.recipeRepository = recipeRepository;
    }

    /** Catalogo completo in ordine alfabetico (card del frontend React). */
    public List<RecipeSummaryDto> findAll() {
        return recipeRepository.findAll(Sort.by("name")).stream()
                .map(RecipeSummaryDto::from)
                .toList();
    }

    /**
     * La conversione in DTO avviene qui, dentro la transazione: ingredienti e passi
     * sono collezioni LAZY e fuori dal service (open-in-view: false) non sarebbero più leggibili.
     *
     * @throws NotFoundException se la ricetta non esiste (HTTP 404)
     */
    public RecipeDetailDto getDetail(Long id) {
        Recipe recipe = recipeRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Ricetta " + id + " non trovata"));
        return RecipeDetailDto.from(recipe);
    }
}
