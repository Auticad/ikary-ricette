package com.ikary.multidb.entity;

import java.util.HashSet;
import java.util.Set;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Cliente del gestionale.
 *
 * Tabella: customers
 * Relazione: N clienti <-> N ingredienti tramite la join table customer_ingredients
 * (la "dispensa": cosa il cliente ha in casa).
 */
@Entity
@Table(
        name = "customers",
        uniqueConstraints = @UniqueConstraint(name = "uk_customers_email", columnNames = "email"))
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 80)
    @Column(name = "first_name", nullable = false, length = 80)
    private String firstName;

    @NotBlank
    @Size(max = 80)
    @Column(name = "last_name", nullable = false, length = 80)
    private String lastName;

    @NotBlank
    @Email
    @Size(max = 150)
    @Column(nullable = false, length = 150)
    private String email;

    /**
     * Dispensa del cliente. Semplice join table senza dati extra,
     * quindi nessuna entity dedicata per customer_ingredients.
     */
    @ManyToMany
    @JoinTable(
            name = "customer_ingredients",
            joinColumns = @JoinColumn(
                    name = "customer_id",
                    foreignKey = @ForeignKey(name = "fk_customer_ingredients_customer")),
            inverseJoinColumns = @JoinColumn(
                    name = "ingredient_id",
                    foreignKey = @ForeignKey(name = "fk_customer_ingredients_ingredient")))
    private Set<Ingredient> pantry = new HashSet<>();

    public Customer() {
    }

    public Customer(String firstName, String lastName, String email) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public Set<Ingredient> getPantry() {
        return pantry;
    }

    public void setPantry(Set<Ingredient> pantry) {
        this.pantry = pantry;
    }
}
