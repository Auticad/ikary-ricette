import type { RecipeSummary } from "../api/recipes";
import { RecipeCard } from "./RecipeCard";

export function RecipeGrid({ recipes }: { recipes: RecipeSummary[] }) {
  return (
    <ul className="recipe-grid">
      {recipes.map((recipe) => (
        <li key={recipe.id}>
          <RecipeCard recipe={recipe} />
        </li>
      ))}
    </ul>
  );
}
