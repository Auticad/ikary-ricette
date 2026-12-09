package com.ikary.multidb.runner;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.ikary.multidb.entity.Course;
import com.ikary.multidb.entity.Customer;
import com.ikary.multidb.entity.Ingredient;
import com.ikary.multidb.entity.Recipe;
import com.ikary.multidb.primary.repository.CustomerRepository;
import com.ikary.multidb.primary.repository.IngredientRepository;
import com.ikary.multidb.primary.repository.RecipeRepository;
import com.ikary.multidb.secondary.repository.ReserveCustomerRepository;
import com.ikary.multidb.secondary.repository.ReserveIngredientRepository;
import com.ikary.multidb.secondary.repository.ReserveRecipeRepository;

/**
 * All'avvio carica lo stesso catalogo (CatalogSeeder) nel database principale e nella riserva.
 * Le due copie sono indipendenti: ogni database ha la sua transazione (due transaction manager).
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final PrimaryStore primary;
    private final ReserveStore reserve;
    private final PlatformTransactionManager primaryTransactionManager;
    private final PlatformTransactionManager secondaryTransactionManager;

    public DataSeeder(RecipeRepository recipeRepository,
                      IngredientRepository ingredientRepository,
                      CustomerRepository customerRepository,
                      ReserveRecipeRepository reserveRecipeRepository,
                      ReserveIngredientRepository reserveIngredientRepository,
                      ReserveCustomerRepository reserveCustomerRepository,
                      @Qualifier("primaryTransactionManager") PlatformTransactionManager primaryTransactionManager,
                      @Qualifier("secondaryTransactionManager") PlatformTransactionManager secondaryTransactionManager) {
        this.primary = new PrimaryStore(recipeRepository, ingredientRepository, customerRepository);
        this.reserve = new ReserveStore(reserveRecipeRepository, reserveIngredientRepository, reserveCustomerRepository);
        this.primaryTransactionManager = primaryTransactionManager;
        this.secondaryTransactionManager = secondaryTransactionManager;
    }

    @Override
    public void run(String... args) {
        new TransactionTemplate(primaryTransactionManager)
                .executeWithoutResult(status -> new CatalogSeeder(primary, "primario").seed());

        // La riserva è un di più: se non si riesce a popolarla l'applicazione parte comunque.
        try {
            new TransactionTemplate(secondaryTransactionManager)
                    .executeWithoutResult(status -> new CatalogSeeder(reserve, "riserva").seed());
        } catch (RuntimeException ex) {
            log.warn("DataSeeder [riserva]: copia di riserva non popolata ({})", ex.getMessage());
        }
    }

    private static final class PrimaryStore implements CatalogStore {
        private final RecipeRepository recipes;
        private final IngredientRepository ingredients;
        private final CustomerRepository customers;

        PrimaryStore(RecipeRepository recipes, IngredientRepository ingredients, CustomerRepository customers) {
            this.recipes = recipes;
            this.ingredients = ingredients;
            this.customers = customers;
        }

        @Override
        public long recipeCount() {
            return recipes.count();
        }

        @Override
        public boolean recipeExists(String name) {
            return recipes.existsByName(name);
        }

        @Override
        public int fillMissingImageUrl(String recipeName, String imageUrl) {
            return recipes.fillMissingImageUrl(recipeName, imageUrl);
        }

        @Override
        public int fillMissingCourse(String recipeName, Course course) {
            return recipes.fillMissingCourse(recipeName, course);
        }

        @Override
        public Optional<Ingredient> findIngredient(String normalizedName) {
            return ingredients.findByName(normalizedName);
        }

        @Override
        public void saveIngredients(Collection<Ingredient> toSave) {
            ingredients.saveAll(toSave);
        }

        @Override
        public void saveRecipes(List<Recipe> toSave) {
            recipes.saveAll(toSave);
        }

        @Override
        public boolean customerExists(String email) {
            return customers.existsByEmail(email);
        }

        @Override
        public void saveCustomer(Customer customer) {
            customers.save(customer);
        }
    }

    private static final class ReserveStore implements CatalogStore {
        private final ReserveRecipeRepository recipes;
        private final ReserveIngredientRepository ingredients;
        private final ReserveCustomerRepository customers;

        ReserveStore(ReserveRecipeRepository recipes, ReserveIngredientRepository ingredients,
                     ReserveCustomerRepository customers) {
            this.recipes = recipes;
            this.ingredients = ingredients;
            this.customers = customers;
        }

        @Override
        public long recipeCount() {
            return recipes.count();
        }

        @Override
        public boolean recipeExists(String name) {
            return recipes.existsByName(name);
        }

        @Override
        public int fillMissingImageUrl(String recipeName, String imageUrl) {
            return recipes.fillMissingImageUrl(recipeName, imageUrl);
        }

        @Override
        public int fillMissingCourse(String recipeName, Course course) {
            return recipes.fillMissingCourse(recipeName, course);
        }

        @Override
        public Optional<Ingredient> findIngredient(String normalizedName) {
            return ingredients.findByName(normalizedName);
        }

        @Override
        public void saveIngredients(Collection<Ingredient> toSave) {
            ingredients.saveAll(toSave);
        }

        @Override
        public void saveRecipes(List<Recipe> toSave) {
            recipes.saveAll(toSave);
        }

        @Override
        public boolean customerExists(String email) {
            return customers.existsByEmail(email);
        }

        @Override
        public void saveCustomer(Customer customer) {
            customers.save(customer);
        }
    }
}
