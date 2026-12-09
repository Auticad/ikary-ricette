package com.ikary.multidb.primary.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ikary.multidb.entity.Course;
import com.ikary.multidb.entity.Recipe;

public interface RecipeRepository extends JpaRepository<Recipe, Long> {

    /** Tutte le ricette con ingredienti già caricati, per il confronto con la dispensa. */
    @Query("SELECT DISTINCT r FROM Recipe r LEFT JOIN FETCH r.ingredients ri LEFT JOIN FETCH ri.ingredient")
    List<Recipe> findAllWithIngredients();

    /** Usato dal DataSeeder per non inserire due volte la stessa ricetta. */
    boolean existsByName(String name);

    /**
     * Completa la foto di una ricetta inserita da una versione precedente del catalogo.
     * Aggiorna solo se image_url è ancora vuota: una foto cambiata a mano non viene sovrascritta.
     * Va eseguita dentro una transazione (DataSeeder usa TransactionTemplate).
     */
    @Modifying
    @Query("UPDATE Recipe r SET r.imageUrl = :imageUrl WHERE r.name = :name AND r.imageUrl IS NULL")
    int fillMissingImageUrl(@Param("name") String name, @Param("imageUrl") String imageUrl);

    /** Come fillMissingImageUrl, per il tipo di piatto (colonna aggiunta dopo le prime versioni). */
    @Modifying
    @Query("UPDATE Recipe r SET r.course = :course WHERE r.name = :name AND r.course IS NULL")
    int fillMissingCourse(@Param("name") String name, @Param("course") Course course);
}
