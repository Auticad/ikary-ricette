package com.ikary.multidb.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ikary.multidb.entity.Customer;
import com.ikary.multidb.entity.Ingredient;
import com.ikary.multidb.exception.NotFoundException;
import com.ikary.multidb.primary.repository.CustomerRepository;
import com.ikary.multidb.primary.repository.IngredientRepository;

@ExtendWith(MockitoExtension.class)
class PantryServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private IngredientRepository ingredientRepository;

    @InjectMocks
    private PantryService service;

    private Customer customer;
    private Ingredient ing1;
    private Ingredient ing2;
    private Ingredient ing5;

    private static Ingredient ingredient(long id, String name) {
        Ingredient i = new Ingredient(name);
        i.setId(id);
        return i;
    }

    @BeforeEach
    void setUp() {
        ing1 = ingredient(1, "farina");
        ing2 = ingredient(2, "uova");
        ing5 = ingredient(5, "sale");
        customer = new Customer("Mario", "Rossi", "mario.rossi@example.com");
        customer.setId(1L);
        customer.setPantry(new HashSet<>(Set.of(ing5)));
    }

    @Test
    void replacePantryIgnoraDuplicati() {
        when(customerRepository.findWithPantryById(1L)).thenReturn(Optional.of(customer));
        when(ingredientRepository.findAllById(Set.of(1L, 2L))).thenReturn(List.of(ing1, ing2));

        var result = service.replacePantry(1L, List.of(1L, 2L, 2L));

        assertEquals(2, result.size());
        assertEquals(Set.of(ing1, ing2), customer.getPantry());
        verify(ingredientRepository).findAllById(Set.of(1L, 2L));
    }

    @Test
    void replacePantryIdInesistenteLancia404SenzaModifiche() {
        when(customerRepository.findWithPantryById(1L)).thenReturn(Optional.of(customer));
        when(ingredientRepository.findAllById(Set.of(1L, 99L))).thenReturn(List.of(ing1));

        assertThrows(NotFoundException.class, () -> service.replacePantry(1L, List.of(1L, 99L)));
        assertEquals(Set.of(ing5), customer.getPantry());
    }

    @Test
    void getPantryClienteInesistenteLancia404() {
        when(customerRepository.findWithPantryById(42L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.getPantry(42L));
    }
}
