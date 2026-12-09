import { DIFFICULTY_LABELS, type RecipeSummary } from "../api/recipes";

type MetaFields = Pick<
  RecipeSummary,
  "difficulty" | "totalTimeMinutes" | "servings" | "caloriesPerServing" | "rating"
>;

/** Riga di dati della ricetta, condivisa da card e dettaglio. */
export function RecipeMeta({ recipe }: { recipe: MetaFields }) {
  return (
    <ul className="recipe-facts" aria-label="Informazioni sulla ricetta">
      <li className={`difficulty difficulty-${recipe.difficulty.toLowerCase()}`}>
        {DIFFICULTY_LABELS[recipe.difficulty]}
      </li>
      <li>⏱ {recipe.totalTimeMinutes} min</li>
      <li>🍽 {recipe.servings} porzioni</li>
      {recipe.caloriesPerServing != null && <li>{recipe.caloriesPerServing} kcal</li>}
      {recipe.rating != null && (
        <li aria-label={`Voto ${recipe.rating} su 5`}>★ {recipe.rating.toFixed(1)}</li>
      )}
    </ul>
  );
}
