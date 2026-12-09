package com.ikary.multidb.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Singolo passo di una ricetta ("Come fare questa ricetta" nella card).
 *
 * Tabella: recipe_instructions
 * Relazione: N passi -> 1 ricetta (FK recipe_id -> recipes.id).
 * Vincolo: nella stessa ricetta non possono esistere due passi con lo stesso numero.
 */
@Entity
@Table(
        name = "recipe_instructions",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_recipe_instructions_recipe_step",
                columnNames = {"recipe_id", "step_number"}))
public class RecipeInstruction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Posizione del passo nella ricetta: 1, 2, 3... */
    @NotNull
    @Min(1)
    @Column(name = "step_number", nullable = false)
    private Integer stepNumber;

    @NotBlank
    @Size(max = 1000)
    @Column(nullable = false, length = 1000)
    private String instruction;

    /**
     * Lato proprietario della relazione: qui vive la FK recipe_id.
     * @JsonIgnore evita il ciclo infinito Recipe -> passi -> Recipe nel JSON.
     */
    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "recipe_id",
            nullable = false,
            foreignKey = @ForeignKey(name = "fk_recipe_instructions_recipe"))
    private Recipe recipe;

    public RecipeInstruction() {
    }

    public RecipeInstruction(Integer stepNumber, String instruction) {
        this.stepNumber = stepNumber;
        this.instruction = instruction;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Integer getStepNumber() {
        return stepNumber;
    }

    public void setStepNumber(Integer stepNumber) {
        this.stepNumber = stepNumber;
    }

    public String getInstruction() {
        return instruction;
    }

    public void setInstruction(String instruction) {
        this.instruction = instruction;
    }

    public Recipe getRecipe() {
        return recipe;
    }

    public void setRecipe(Recipe recipe) {
        this.recipe = recipe;
    }
}
