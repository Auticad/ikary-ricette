package com.ikary.multidb.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ikary.multidb.entity.Customer;
import com.ikary.multidb.exception.ConflictException;
import com.ikary.multidb.primary.repository.CustomerRepository;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @InjectMocks
    private CustomerService service;

    @Test
    void createConEmailLiberaSalvaIlCliente() {
        when(customerRepository.existsByEmail("anna@example.com")).thenReturn(false);
        when(customerRepository.save(any(Customer.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Customer saved = service.create("Anna", "Verdi", "anna@example.com");

        assertEquals("Anna", saved.getFirstName());
        assertEquals("Verdi", saved.getLastName());
        assertEquals("anna@example.com", saved.getEmail());
        verify(customerRepository).save(any(Customer.class));
    }

    @Test
    void createConEmailGiaRegistrataLanciaConflictSenzaSalvare() {
        when(customerRepository.existsByEmail("mario.rossi@example.com")).thenReturn(true);

        ConflictException ex = assertThrows(ConflictException.class,
                () -> service.create("Mario", "Rossi", "mario.rossi@example.com"));

        assertEquals("Email già registrata: mario.rossi@example.com", ex.getMessage());
        verify(customerRepository, never()).save(any(Customer.class));
    }
}
