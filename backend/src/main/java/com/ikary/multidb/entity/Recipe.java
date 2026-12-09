package com.ikary.multidb.entity;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Ricetta mostrata nelle card di backend/fetch-ikary/recipes.js.
 *
 * Tabelle generate:
 *  - recipes               : dati singoli della ricetta
 *  - recipe_instructions   : passi ordinati, vedi RecipeInstruction (relazione 1 -> N)
 *  - recipe_ingredients    : ingredienti + quantità, vedi RecipeIngredient (relazione 1 -> N)
 */
@Entity
@Table(name = "recipes")
public class Recipe {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 150)
    @Column(nullable = false, length = 150)
    private String name;

    @Size(max = 500)
    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @NotBlank
    @Size(max = 50)
    @Column(nullable = false, length = 50)
    private String cuisine;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Difficulty difficulty;

    /**
     * Tipo di piatto (filtro del catalogo). Nullable: le ricette create prima della colonna
     * vengono completate all'avvio da CatalogSeeder (fillMissingCourse).
     */
    @Enumerated(EnumType.STRING)
    @Column(length = 12)
    private Course course;

    @NotNull
    @Min(1)
    @Column(nullable = false)
    private Integer servings;

    @NotNull
    @Min(0)
    @Column(name = "prep_time_minutes", nullable = false)
    private Integer prepTimeMinutes;

    @NotNull
    @Min(0)
    @Column(name = "cook_time_minutes", nullable = false)
    private Integer cookTimeMinutes;

    @Min(0)
    @Column(name = "calories_per_serving")
    private Integer caloriesPerServing;

    @DecimalMin("0.0")
    @DecimalMax("5.0")
    @Column(precision = 2, scale = 1)
    private BigDecimal rating;

    /**
     * Relazione 1 -> N: una ricetta ha molti passi (entity RecipeInstruction).
     * mappedBy = "recipe": la FK sta in recipe_instructions.recipe_id.
     * cascade ALL + orphanRemoval: i passi si salvano/cancellano con la ricetta.
     */
    @OneToMany(mappedBy = "recipe", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("stepNumber ASC")
    private List<@Valid RecipeInstruction> instructions = new ArrayList<>();

    public Recipe() {
    }

    /** Aggiunge un passo mantenendo allineati i due lati della relazione. */
    public void addInstruction(RecipeInstruction step) {
        instructions.add(step);
        step.setRecipe(this);
    }

    /** Rimuove un passo; con orphanRemoval viene cancellato anche dal DB. */
    public void removeInstruction(RecipeInstruction step) {
        instructions.remove(step);
        step.setRecipe(null);
    }

    /**
     * Relazione 1 -> N verso recipe_ingredients (entity RecipeIngredient).
     * Set e non List: con due List caricate insieme (instructions + ingredients)
     * Hibernate lancerebbe MultipleBagFetchException.
     */
    @OneToMany(mappedBy = "recipe", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<@Valid RecipeIngredient> ingredients = new HashSet<>();

    /** Aggiunge un ingrediente con la sua quantità, allineando i due lati della relazione. */
    public void addIngredient(Ingredient ingredient, String quantity) {
        RecipeIngredient ri = new RecipeIngredient(ingredient, quantity);
        ri.setRecipe(this);
        ingredients.add(ri);
    }

    /** Tempo totale della card (⏱️): calcolato, non salvato su DB. */
    @Transient
    public int getTotalTimeMinutes() {
        int prep = prepTimeMinutes != null ? prepTimeMinutes : 0;
        int cook = cookTimeMinutes != null ? cookTimeMinutes : 0;
        return prep + cook;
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

    public void setName(String name) {
        this.name = name;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public String getCuisine() {
        return cuisine;
    }

    public void setCuisine(String cuisine) {
        this.cuisine = cuisine;
    }

    public Course getCourse() {
        return course;
    }

    public void setCourse(Course course) {
        this.course = course;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(Difficulty difficulty) {
        this.difficulty = difficulty;
    }

    public Integer getServings() {
        return servings;
    }

    public void setServings(Integer servings) {
        this.servings = servings;
    }

    public Integer getPrepTimeMinutes() {
        return prepTimeMinutes;
    }

    public void setPrepTimeMinutes(Integer prepTimeMinutes) {
        this.prepTimeMinutes = prepTimeMinutes;
    }

    public Integer getCookTimeMinutes() {
        return cookTimeMinutes;
    }

    public void setCookTimeMinutes(Integer cookTimeMinutes) {
        this.cookTimeMinutes = cookTimeMinutes;
    }

    public Integer getCaloriesPerServing() {
        return caloriesPerServing;
    }

    public void setCaloriesPerServing(Integer caloriesPerServing) {
        this.caloriesPerServing = caloriesPerServing;
    }

    public BigDecimal getRating() {
        return rating;
    }

    public void setRating(BigDecimal rating) {
        this.rating = rating;
    }

    public List<@Valid RecipeInstruction> getInstructions() {
        return instructions;
    }

    public void setInstructions(List<@Valid RecipeInstruction> instructions) {
        this.instructions = instructions;
    }

    public Set<@Valid RecipeIngredient> getIngredients() {
        return ingredients;
    }

    public void setIngredients(Set<@Valid RecipeIngredient> ingredients) {
        this.ingredients = ingredients;
    }
}
