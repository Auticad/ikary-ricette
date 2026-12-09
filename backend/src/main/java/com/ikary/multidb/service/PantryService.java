package com.ikary.multidb.service;

import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ikary.multidb.entity.Customer;
import com.ikary.multidb.entity.Ingredient;
import com.ikary.multidb.exception.NotFoundException;
import com.ikary.multidb.primary.repository.CustomerRepository;
import com.ikary.multidb.primary.repository.IngredientRepository;


/** Lettura e modifica della dispensa (ingredienti che il cliente ha in casa). */
@Service
@Transactional
public class PantryService {

    private final CustomerRepository customerRepository;
    private final IngredientRepository ingredientRepository;

    public PantryService(CustomerRepository customerRepository, IngredientRepository ingredientRepository) {
        this.customerRepository = customerRepository;
        this.ingredientRepository = ingredientRepository;
    }

    /** Dispensa del cliente, ordinata per nome. */
    @Transactional(readOnly = true)
    public List<Ingredient> getPantry(Long customerId) {
        return sortedByName(loadCustomer(customerId).getPantry());
    }

    /**
     * Sostituisce l'intera dispensa. Gli id duplicati vengono ignorati.
     * Se anche un solo id non esiste lancia NotFoundException senza modificare nulla.
     */
    public List<Ingredient> replacePantry(Long customerId, Collection<Long> ingredientIds) {
        Customer customer = loadCustomer(customerId);
        Set<Long> distinctIds = new LinkedHashSet<>(ingredientIds);

        List<Ingredient> found = ingredientRepository.findAllById(distinctIds);
        if (found.size() < distinctIds.size()) {
            Set<Long> foundIds = found.stream().map(Ingredient::getId).collect(Collectors.toSet());
            List<Long> missing = distinctIds.stream().filter(id -> !foundIds.contains(id)).toList();
            throw new NotFoundException("Ingredienti non trovati: " + missing);
        }

        customer.setPantry(new HashSet<>(found));
        return sortedByName(customer.getPantry());
    }

    private Customer loadCustomer(Long customerId) {
        return customerRepository.findWithPantryById(customerId)
                .orElseThrow(() -> new NotFoundException("Cliente " + customerId + " non trovato"));
    }

    private static List<Ingredient> sortedByName(Collection<Ingredient> ingredients) {
        return ingredients.stream().sorted(Comparator.comparing(Ingredient::getName)).toList();
    }
}
