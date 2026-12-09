import { Link } from "react-router";
import { courseAndCuisine, type RecipeSummary } from "../api/recipes";
import { RecipeImage } from "./RecipeImage";
import { RecipeMeta } from "./RecipeMeta";

/**
 * Card del catalogo, con la stessa struttura delle card di fetch-ikary (recipe-img + recipe-content).
 * Tutta la card è cliccabile tramite il link del titolo (pseudo-elemento ::after in CSS),
 * così c'è un solo elemento focalizzabile da tastiera.
 */
export function RecipeCard({ recipe }: { recipe: RecipeSummary }) {
  return (
    <article className="recipe-card recipe-card-link">
      <RecipeImage src={recipe.imageUrl} alt="" className="recipe-img" />
      <div className="recipe-content">
        <p className="recipe-cuisine">{courseAndCuisine(recipe)}</p>
        <h3 className="recipe-title">
          <Link to={`/recipes/${recipe.id}`} className="stretched-link">
            {recipe.name}
          </Link>
        </h3>
        <RecipeMeta recipe={recipe} />
      </div>
    </article>
  );
}
