import { useId, useState } from "react";
import type { RecipeSuggestion } from "../api/pantry";
import { RecipeDetails } from "./RecipeDetails";
import { RecipeImage } from "./RecipeImage";

/** Card di una ricetta suggerita (createRecipeCard() di fetch-ikary). */
export function SuggestionCard({ recipe }: { recipe: RecipeSuggestion }) {
  // requested: il dettaglio è stato chiesto almeno una volta (si scarica solo al primo clic).
  // open: pannello visibile. Chiudendo, il pannello resta montato e nascosto: nessuna nuova richiesta.
  const [requested, setRequested] = useState(false);
  const [open, setOpen] = useState(false);
  const detailsId = useId();

  function toggleDetails() {
    setRequested(true);
    setOpen((value) => !value);
  }

  return (
    <article className="recipe-card">
      <RecipeImage src={recipe.imageUrl} alt={recipe.name} className="recipe-img" />

      <div className="recipe-content">
        <h3 className="recipe-title">{recipe.name}</h3>

        {recipe.canCook ? (
          <span className="recipe-badge badge-ok">✔ Puoi prepararla!</span>
        ) : (
          <span className="recipe-badge badge-missing">
            🧺 Hai {recipe.matchedCount} ingredienti su {recipe.requiredCount}
          </span>
        )}

        {recipe.missingIngredients.length > 0 && (
          <>
            <h4 className="recipe-subtitle">Ti manca</h4>
            <ul className="recipe-missing">
              {recipe.missingIngredients.map((name) => (
                <li key={name}>{name}</li>
              ))}
            </ul>
          </>
        )}

        <button
          type="button"
          className="recipe-btn"
          onClick={toggleDetails}
          aria-expanded={open}
          aria-controls={detailsId}
        >
          {open ? "Nascondi" : "Come si prepara"}
        </button>

        <div id={detailsId} className="recipe-details" hidden={!open}>
          {requested && <RecipeDetails recipeId={recipe.recipeId} />}
        </div>
      </div>
    </article>
  );
}
