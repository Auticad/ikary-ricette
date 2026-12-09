package com.ikary.multidb.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ikary.multidb.entity.Ingredient;
import com.ikary.multidb.primary.repository.IngredientRepository;


/** Catalogo degli ingredienti. */
@Service
@Transactional(readOnly = true)
public class IngredientService {

    private final IngredientRepository ingredientRepository;

    public IngredientService(IngredientRepository ingredientRepository) {
        this.ingredientRepository = ingredientRepository;
    }

    /** Tutti gli ingredienti in ordine alfabetico (per le checkbox del frontend). */
    public List<Ingredient> findAllSortedByName() {
        return ingredientRepository.findAllByOrderByNameAsc();
    }
}
