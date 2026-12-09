import { DIFFICULTY_LABELS, recipePath, type RecipeDetail } from "../api/recipes";
import { useApi } from "../hooks/useApi";

/** Riga di dati come fillDetails() di fetch-ikary: "Facile · 25 min · 2 porzioni · 520 kcal · voto 4.5". */
function metaLine(detail: RecipeDetail): string {
  return [
    DIFFICULTY_LABELS[detail.difficulty] ?? detail.difficulty,
    `${detail.totalTimeMinutes} min`,
    `${detail.servings} porzioni`,
    detail.caloriesPerServing != null ? `${detail.caloriesPerServing} kcal` : null,
    detail.rating != null ? `voto ${detail.rating}` : null,
  ]
    .filter(Boolean)
    .join(" · ");
}

/** Pannello "Come si prepara": GET /api/recipes/{id}, montato solo al primo clic. */
export function RecipeDetails({ recipeId }: { recipeId: number }) {
  const detail = useApi<RecipeDetail>(recipePath(recipeId));

  switch (detail.status) {
    case "loading":
      return <p className="recipe-meta">Caricamento…</p>;
    case "error":
      return <p role="alert">Errore nel caricamento del dettaglio.</p>;
    case "empty":
    case "success": {
      const d = detail.data;
      return (
        <>
          <p className="recipe-meta">{metaLine(d)}</p>

          <h4 className="recipe-subtitle">Ingredienti</h4>
          <ul className="recipe-ingredients">
            {d.ingredients.map((line) => (
              <li key={line.name}>{line.quantity ? `${line.name} — ${line.quantity}` : line.name}</li>
            ))}
          </ul>

          <h4 className="recipe-subtitle">Preparazione</h4>
          <ol className="recipe-steps">
            {d.instructions.map((step) => (
              <li key={step.stepNumber}>{step.instruction}</li>
            ))}
          </ol>
        </>
      );
    }
  }
}
