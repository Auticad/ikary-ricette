package com.ikary.multidb.secondary.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ikary.multidb.entity.Customer;

/** Clienti della copia di riserva (altro_db). Stessa entity del primario, database diverso. */
public interface ReserveCustomerRepository extends JpaRepository<Customer, Long> {

    @Query("SELECT c FROM Customer c LEFT JOIN FETCH c.pantry WHERE c.id = :id")
    Optional<Customer> findWithPantryById(@Param("id") Long id);

    boolean existsByEmail(String email);
}
