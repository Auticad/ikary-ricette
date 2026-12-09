package com.ikary.multidb.runner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ikary.multidb.entity.Course;
import com.ikary.multidb.entity.Customer;
import com.ikary.multidb.entity.Ingredient;
import com.ikary.multidb.entity.Recipe;
import com.ikary.multidb.entity.RecipeIngredient;

/**
 * Il seed gira su un CatalogStore simulato: stessa logica per primario e riserva.
 * Il catalogo è quello vero (src/main/resources/catalog/recipes.json).
 * Caso reale: recipes svuotata a mano, ma ingredients e customers ancora pieni: il seed non deve
 * reinserire nomi/email esistenti (violerebbe i vincoli UNIQUE e impedirebbe l'avvio dell'app).
 */
@ExtendWith(MockitoExtension.class)
class CatalogSeederTest {

    @Mock
    private CatalogStore store;

    private CatalogSeeder seeder;

    @BeforeEach
    void setUp() {
        seeder = new CatalogSeeder(store, "test");
    }

    @Test
    @SuppressWarnings("unchecked")
    void seedRiusaIngredientiGiaPresentiNelDb() {
        Ingredient existing = new Ingredient("spaghetti");
        existing.setId(7L);
        when(store.findIngredient("spaghetti")).thenReturn(Optional.of(existing));

        seeder.seed();

        ArgumentCaptor<List<Recipe>> captor = ArgumentCaptor.forClass(List.class);
        verify(store).saveRecipes(captor.capture());
        Recipe pomodoro = captor.getValue().get(0);
        Ingredient spaghettiUsato = pomodoro.getIngredients().stream()
                .map(RecipeIngredient::getIngredient)
                .filter(i -> i.getName().equals("spaghetti"))
                .findFirst()
                .orElseThrow();
        assertSame(existing, spaghettiUsato);
    }

    @Test
    void seedNonReinserisceClienteDemoGiaPresente() {
        when(store.customerExists("mario.rossi@example.com")).thenReturn(true);

        seeder.seed();

        verify(store, never()).saveCustomer(any(Customer.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void seedAggiungeSoloLeRicetteMancanti() {
        for (String nome : List.of("Spaghetti al pomodoro", "Spaghetti alla carbonara",
                "Risotto alla parmigiana", "Pancake", "Pizza margherita")) {
            when(store.recipeExists(nome)).thenReturn(true);
        }
        when(store.recipeCount()).thenReturn(5L);

        seeder.seed();

        ArgumentCaptor<List<Recipe>> captor = ArgumentCaptor.forClass(List.class);
        verify(store).saveRecipes(captor.capture());
        List<String> nomi = captor.getValue().stream().map(Recipe::getName).toList();
        List<CatalogSeeder.CatalogRecipe> catalogo = CatalogSeeder.catalog();
        assertEquals(catalogo.size() - 5, nomi.size());
        assertEquals("Aglio, olio e peperoncino", nomi.get(0));
        assertEquals(catalogo.get(catalogo.size() - 1).name(), nomi.get(nomi.size() - 1));
        verify(store, never()).saveCustomer(any(Customer.class));
    }

    @Test
    void seedCompletaLaFotoDelleRicetteGiaPresenti() {
        // Il seeder interroga recipeExists per tutte le 50 ricette: si risponde per ogni nome
        // (con lo stubbing rigoroso di MockitoExtension uno stub sul solo "Pancake" fallirebbe).
        when(store.recipeExists(anyString())).thenAnswer(inv -> "Pancake".equals(inv.getArgument(0)));
        when(store.fillMissingImageUrl("Pancake", "/images/ricette/pancake.jpg")).thenReturn(1);

        seeder.seed();

        verify(store).fillMissingImageUrl("Pancake", "/images/ricette/pancake.jpg");
        verify(store).fillMissingCourse("Pancake", Course.DESSERT);
    }

    @Test
    @SuppressWarnings("unchecked")
    void ricetteNuoveHannoFotoIngredientiEPassi() {
        seeder.seed();

        ArgumentCaptor<List<Recipe>> captor = ArgumentCaptor.forClass(List.class);
        verify(store).saveRecipes(captor.capture());
        Recipe carbonara = captor.getValue().stream()
                .filter(r -> r.getName().equals("Spaghetti alla carbonara"))
                .findFirst()
                .orElseThrow();
        assertEquals("/images/ricette/spaghetti-alla-carbonara.jpg", carbonara.getImageUrl());
        assertEquals(Course.PRIMO, carbonara.getCourse());
        assertEquals(5, carbonara.getIngredients().size());
        assertEquals(4, carbonara.getInstructions().size());
        assertEquals(1, carbonara.getInstructions().get(0).getStepNumber());
    }

    @Test
    void seedNonFaNullaSeIlCatalogoEGiaPresente() {
        when(store.recipeExists(anyString())).thenReturn(true);

        seeder.seed();

        verify(store, never()).saveRecipes(any());
        verify(store, never()).saveCustomer(any(Customer.class));
    }

    @Test
    @SuppressWarnings("unchecked")
    void seedSuDatabaseVuotoCaricaTuttoIlCatalogoEIlClienteDemo() {
        seeder.seed();

        ArgumentCaptor<List<Recipe>> captor = ArgumentCaptor.forClass(List.class);
        verify(store).saveRecipes(captor.capture());
        assertEquals(CatalogSeeder.catalog().size(), captor.getValue().size());
        verify(store).saveCustomer(any(Customer.class));
    }
}
