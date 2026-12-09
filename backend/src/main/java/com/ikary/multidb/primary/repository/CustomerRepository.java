package com.ikary.multidb.primary.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ikary.multidb.entity.Customer;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    /** Carica il cliente insieme alla dispensa in una sola query (evita LazyInitializationException). */
    @Query("SELECT c FROM Customer c LEFT JOIN FETCH c.pantry WHERE c.id = :id")
    Optional<Customer> findWithPantryById(@Param("id") Long id);

    boolean existsByEmail(String email);
}
