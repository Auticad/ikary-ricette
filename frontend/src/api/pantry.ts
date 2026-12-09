/** Tipi e path allineati a CustomerController / IngredientController / FailoverController. */

/** CustomerDto */
export interface Customer {
  id: number;
  firstName: string;
  lastName: string;
  email: string;
}

/** IngredientDto */
export interface Ingredient {
  id: number;
  name: string;
}

/** RecipeSuggestionDto */
export interface RecipeSuggestion {
  recipeId: number;
  name: string;
  imageUrl: string | null;
  canCook: boolean;
  matchedCount: number;
  requiredCount: number;
  missingIngredients: string[];
}

/** FailoverStatusDto */
export interface FailoverStatus {
  simulated: boolean;
  primaryAvailable: boolean;
  activeSource: "PRIMARY" | "RESERVE";
}

export const customersPath = "/customers";
export const ingredientsPath = "/ingredients";
export const pantryPath = (customerId: number) => `/customers/${customerId}/pantry`;
export const suggestionsPath = (customerId: number) => `/customers/${customerId}/recipe-suggestions`;
export const failoverPath = "/failover";
export const failoverSimulationPath = "/failover/simulation";
