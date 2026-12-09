package com.ikary.multidb.entity;

import java.util.Locale;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Ingrediente (solo il nome, es. "farina").
 *
 * Tabella: ingredients
 * Usato da: dispensa del cliente (customer_ingredients) e ricette (recipe_ingredients).
 * Il nome è salvato normalizzato (minuscolo, senza spazi ai bordi) così
 * "Uova" e "uova " sono lo stesso ingrediente.
 */
@Entity
@Table(
        name = "ingredients",
        uniqueConstraints = @UniqueConstraint(name = "uk_ingredients_name", columnNames = "name"))
public class Ingredient {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 100)
    @Column(nullable = false, length = 100)
    private String name;

    public Ingredient() {
    }

    public Ingredient(String name) {
        setName(name);
    }

    /** Setter scritto a mano per applicare sempre la normalizzazione. */
    public void setName(String name) {
        this.name = normalize(name);
    }

    /** "  Uova " -> "uova"; null resta null. */
    public static String normalize(String raw) {
        return raw == null ? null : raw.trim().toLowerCase(Locale.ROOT);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }
}
