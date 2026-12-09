package com.ikary.multidb.primary.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ikary.multidb.entity.Ingredient;

public interface IngredientRepository extends JpaRepository<Ingredient, Long> {

    /** Il nome va passato già normalizzato (Ingredient.normalize). */
    Optional<Ingredient> findByName(String name);

    List<Ingredient> findAllByOrderByNameAsc();
}
