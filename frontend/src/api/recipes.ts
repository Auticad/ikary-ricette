/** Tipi allineati ai DTO del backend Spring (package com.ikary.multidb.dto). */

export type Difficulty = "EASY" | "MEDIUM" | "HARD";

/** entity Course - tipo di piatto */
export type Course = "ANTIPASTO" | "PRIMO" | "SECONDO" | "CONTORNO" | "DESSERT" | "LIEVITATO";

/** Ordine dei pulsanti del filtro: quello di un menu. */
export const COURSE_ORDER: readonly Course[] = [
  "ANTIPASTO",
  "PRIMO",
  "SECONDO",
  "CONTORNO",
  "LIEVITATO",
  "DESSERT",
];

/** Etichette del filtro del catalogo. */
export const COURSE_PLURAL_LABELS: Record<Course, string> = {
  ANTIPASTO: "Antipasti",
  PRIMO: "Primi",
  SECONDO: "Secondi",
  CONTORNO: "Contorni",
  LIEVITATO: "Pizze e focacce",
  DESSERT: "Dessert",
};

/** Etichetta sulla card di una singola ricetta. */
export const COURSE_LABELS: Record<Course, string> = {
  ANTIPASTO: "Antipasto",
  PRIMO: "Primo",
  SECONDO: "Secondo",
  CONTORNO: "Contorno",
  LIEVITATO: "Pizza e focaccia",
  DESSERT: "Dessert",
};

/** Riga "Primo · Italian" di card e dettaglio. */
export function courseAndCuisine(recipe: { course: Course | null; cuisine: string }): string {
  return recipe.course ? `${COURSE_LABELS[recipe.course]} · ${recipe.cuisine}` : recipe.cuisine;
}

/** "?tipo=primo" -> "PRIMO"; valore sconosciuto -> null (tutte). */
export function parseCourse(value: string | null): Course | null {
  const upper = value?.toUpperCase();
  return COURSE_ORDER.find((course) => course === upper) ?? null;
}

/** RecipeSummaryDto - GET /api/recipes */
export interface RecipeSummary {
  id: number;
  name: string;
  imageUrl: string | null;
  cuisine: string;
  /** null solo per ricette create da versioni precedenti e non ancora completate dal seed. */
  course: Course | null;
  difficulty: Difficulty;
  servings: number;
  totalTimeMinutes: number;
  caloriesPerServing: number | null;
  /** BigDecimal serializzato da Jackson come numero (es. 4.6). */
  rating: number | null;
}

/** RecipeDetailDto - GET /api/recipes/{id} */
export interface RecipeDetail extends RecipeSummary {
  prepTimeMinutes: number;
  cookTimeMinutes: number;
  ingredients: { name: string; quantity: string | null }[];
  instructions: { stepNumber: number; instruction: string }[];
}

export const recipesPath = "/recipes";
export const recipePath = (id: number) => `/recipes/${id}`;

export const DIFFICULTY_LABELS: Record<Difficulty, string> = {
  EASY: "Facile",
  MEDIUM: "Media",
  HARD: "Difficile",
};
