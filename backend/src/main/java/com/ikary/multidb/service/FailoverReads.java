package com.ikary.multidb.service;

import java.sql.SQLNonTransientConnectionException;
import java.sql.SQLRecoverableException;
import java.sql.SQLTransientConnectionException;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.CannotCreateTransactionException;

import com.ikary.multidb.dto.CustomerDto;
import com.ikary.multidb.dto.IngredientDto;
import com.ikary.multidb.dto.RecipeDetailDto;
import com.ikary.multidb.dto.RecipeSuggestionDto;
import com.ikary.multidb.dto.RecipeSummaryDto;

/**
 * Tutte le LETTURE dell'API passano da qui: si prova il primario e, se non è utilizzabile
 * (guasto simulato, errore di connessione), si risponde dalla riserva.
 *
 * Questa classe NON è transazionale di proposito: la transazione si apre dentro i service
 * (primario o riserva). Se il primario è giù l'errore nasce all'apertura della transazione,
 * cioè fuori dal metodo del service: per intercettarlo bisogna stare un livello sopra.
 *
 * Gli errori "di dominio" (NotFoundException, ...) NON attivano la riserva: sono risposte corrette.
 */
@Service
public class FailoverReads {

    private static final Logger log = LoggerFactory.getLogger(FailoverReads.class);

    private final PrimaryHealth health;
    private final IngredientService ingredientService;
    private final CustomerService customerService;
    private final PantryService pantryService;
    private final RecipeSuggestionService recipeSuggestionService;
    private final RecipeService recipeService;
    private final ReserveReadService reserve;

    public FailoverReads(PrimaryHealth health,
                         IngredientService ingredientService,
                         CustomerService customerService,
                         PantryService pantryService,
                         RecipeSuggestionService recipeSuggestionService,
                         RecipeService recipeService,
                         ReserveReadService reserve) {
        this.health = health;
        this.ingredientService = ingredientService;
        this.customerService = customerService;
        this.pantryService = pantryService;
        this.recipeSuggestionService = recipeSuggestionService;
        this.recipeService = recipeService;
        this.reserve = reserve;
    }

    public ReadResult<List<IngredientDto>> ingredients() {
        return read(
                () -> ingredientService.findAllSortedByName().stream().map(IngredientDto::from).toList(),
                () -> reserve.ingredients().stream().map(IngredientDto::from).toList());
    }

    public ReadResult<List<CustomerDto>> customers() {
        return read(
                () -> customerService.findAll().stream().map(CustomerDto::from).toList(),
                () -> reserve.customers().stream().map(CustomerDto::from).toList());
    }

    public ReadResult<List<IngredientDto>> pantry(Long customerId) {
        return read(
                () -> pantryService.getPantry(customerId).stream().map(IngredientDto::from).toList(),
                () -> reserve.pantry(customerId).stream().map(IngredientDto::from).toList());
    }

    public ReadResult<List<RecipeSuggestionDto>> suggestions(Long customerId) {
        return read(
                () -> recipeSuggestionService.suggestFor(customerId),
                () -> reserve.suggestions(customerId));
    }

    /** Ricette preparabili (anche in parte) con gli ingredienti indicati: usato dal chatbot. */
    public ReadResult<List<RecipeSuggestionDto>> suggestionsForIngredients(Set<Long> ingredientIds) {
        return read(
                () -> recipeSuggestionService.suggestForIngredients(ingredientIds),
                () -> reserve.suggestionsForIngredients(ingredientIds));
    }

    public ReadResult<List<RecipeSummaryDto>> recipes() {
        return read(recipeService::findAll, reserve::recipes);
    }

    public ReadResult<RecipeDetailDto> recipe(Long id) {
        return read(
                () -> recipeService.getDetail(id),
                () -> reserve.recipeDetail(id));
    }

    private <T> ReadResult<T> read(Supplier<T> fromPrimary, Supplier<T> fromReserve) {
        return readWithFallback(health, fromPrimary, fromReserve);
    }

    /**
     * Logica di failover riusabile anche da altri service del package (es. AppUserService,
     * AppUserDetailsService): primario se utilizzabile, riserva se c'è un problema di connessione.
     */
    static <T> ReadResult<T> readWithFallback(PrimaryHealth health,
                                              Supplier<T> fromPrimary,
                                              Supplier<T> fromReserve) {
        if (health.isUsable()) {
            try {
                T data = fromPrimary.get();
                health.markRecovered();
                return new ReadResult<>(data, DataOrigin.PRIMARY);
            } catch (RuntimeException ex) {
                if (!isConnectionProblem(ex)) {
                    throw ex;
                }
                log.warn("Database principale non raggiungibile ({}): le letture passano alla riserva",
                        ex.getClass().getSimpleName());
                health.markFailure();
            }
        }
        return new ReadResult<>(fromReserve.get(), DataOrigin.RESERVE);
    }

    /** Risale la catena delle cause cercando un problema di connessione al database. */
    static boolean isConnectionProblem(Throwable error) {
        Throwable current = error;
        for (int depth = 0; current != null && depth < 10; depth++) {
            if (current instanceof CannotCreateTransactionException
                    || current instanceof DataAccessResourceFailureException
                    || current instanceof SQLTransientConnectionException
                    || current instanceof SQLNonTransientConnectionException
                    || current instanceof SQLRecoverableException) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
