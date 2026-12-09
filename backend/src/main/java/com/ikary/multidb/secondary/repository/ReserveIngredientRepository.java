package com.ikary.multidb.secondary.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ikary.multidb.entity.Ingredient;

/** Ingredienti della copia di riserva (altro_db). */
public interface ReserveIngredientRepository extends JpaRepository<Ingredient, Long> {

    /** Il nome va passato già normalizzato (Ingredient.normalize). */
    Optional<Ingredient> findByName(String name);

    List<Ingredient> findAllByOrderByNameAsc();
}
