package com.ikary.multidb.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ikary.multidb.entity.Customer;
import com.ikary.multidb.exception.ConflictException;
import com.ikary.multidb.primary.repository.CustomerRepository;


/** Anagrafica clienti: elenco e creazione. */
@Service
@Transactional
public class CustomerService {

    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @Transactional(readOnly = true)
    public List<Customer> findAll() {
        return customerRepository.findAll();
    }

    /**
     * Crea un cliente.
     *
     * @throws ConflictException se l'email è già registrata (HTTP 409 con messaggio chiaro)
     */
    public Customer create(String firstName, String lastName, String email) {
        if (customerRepository.existsByEmail(email)) {
            throw new ConflictException("Email già registrata: " + email);
        }
        return customerRepository.save(new Customer(firstName, lastName, email));
    }
}
