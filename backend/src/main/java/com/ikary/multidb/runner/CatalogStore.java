package com.ikary.multidb.runner;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.ikary.multidb.entity.Course;
import com.ikary.multidb.entity.Customer;
import com.ikary.multidb.entity.Ingredient;
import com.ikary.multidb.entity.Recipe;

/**
 * Le sole operazioni di cui il seed ha bisogno su un database.
 * Esistono due implementazioni (primario e riserva) perché i repository dei due database
 * sono tipi diversi, pur gestendo le stesse entity.
 */
public interface CatalogStore {

    long recipeCount();

    boolean recipeExists(String name);

    /**
     * Imposta la foto di una ricetta già presente SOLO se non ne ha una (database creato con la versione a 9 ricette).
     * @return numero di righe aggiornate (0 o 1)
     */
    int fillMissingImageUrl(String recipeName, String imageUrl);

    /** Imposta il tipo di piatto SOLO se manca (ricette create prima della colonna course). */
    int fillMissingCourse(String recipeName, Course course);

    /** Il nome va passato già normalizzato (Ingredient.normalize). */
    Optional<Ingredient> findIngredient(String normalizedName);

    void saveIngredients(Collection<Ingredient> ingredients);

    void saveRecipes(List<Recipe> recipes);

    boolean customerExists(String email);

    void saveCustomer(Customer customer);
}
