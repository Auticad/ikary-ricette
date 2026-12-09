import { Link, useParams } from "react-router";
import { ApiError } from "../api/client";
import { courseAndCuisine, recipePath, type RecipeDetail } from "../api/recipes";
import { DataSourceBadge } from "../components/DataSourceBadge";
import { PhotoCredit } from "../components/PhotoCredit";
import { RecipeImage } from "../components/RecipeImage";
import { RecipeMeta } from "../components/RecipeMeta";
import { EmptyState, ErrorMessage, Loading } from "../components/StatusMessage";
import { useApi } from "../hooks/useApi";
import { NotFoundPage } from "./NotFoundPage";

/** Valida il parametro di rotta prima di chiamare il backend. */
function parseId(raw: string | undefined): number | null {
  if (!raw || !/^\d+$/.test(raw)) return null;
  const id = Number(raw);
  return Number.isSafeInteger(id) && id > 0 ? id : null;
}

export function RecipeDetailPage() {
  const id = parseId(useParams().id);
  if (id === null) return <NotFoundPage />;
  // key: cambiando ricetta il componente riparte da zero (stato pulito)
  return <RecipeDetailView key={id} id={id} />;
}

function RecipeDetailView({ id }: { id: number }) {
  const recipe = useApi<RecipeDetail>(recipePath(id));

  return (
    <>
      <p className="back-link">
        <Link to="/catalogo">← Torna al catalogo</Link>
      </p>

      {(() => {
        switch (recipe.status) {
          case "loading":
            return <Loading label="Caricamento ricetta…" />;
          case "error":
            if (recipe.error instanceof ApiError && recipe.error.status === 404) {
              return (
                <>
                  <title>Ricetta non trovata · Ikary</title>
                  <EmptyState>La ricetta #{id} non esiste.</EmptyState>
                </>
              );
            }
            return <ErrorMessage error={recipe.error} onRetry={recipe.reload} />;
          case "empty":
          case "success":
            return <RecipeArticle recipe={recipe.data} />;
        }
      })()}
    </>
  );
}

function RecipeArticle({ recipe }: { recipe: RecipeDetail }) {
  return (
    <article className="recipe-detail">
      <title>{`${recipe.name} · Ikary`}</title>

      <header className="recipe-detail-head">
        <figure className="recipe-figure">
          <RecipeImage src={recipe.imageUrl} alt={recipe.name} className="recipe-detail-image" />
          <PhotoCredit imageUrl={recipe.imageUrl} />
        </figure>
        <div>
          <p className="recipe-cuisine">{courseAndCuisine(recipe)}</p>
          <h1>{recipe.name}</h1>
          <RecipeMeta recipe={recipe} />
          <p className="muted">
            Preparazione {recipe.prepTimeMinutes} min · Cottura {recipe.cookTimeMinutes} min
          </p>
          <DataSourceBadge />
        </div>
      </header>

      <div className="recipe-detail-body">
        <section aria-labelledby="ingredients-title">
          <h2 id="ingredients-title">Ingredienti</h2>
          {recipe.ingredients.length === 0 ? (
            <p className="muted">Nessun ingrediente registrato.</p>
          ) : (
            <ul className="ingredient-list">
              {recipe.ingredients.map((line) => (
                <li key={line.name}>
                  <span>{line.name}</span>
                  {line.quantity && <span className="quantity">{line.quantity}</span>}
                </li>
              ))}
            </ul>
          )}
        </section>

        <section aria-labelledby="steps-title">
          <h2 id="steps-title">Preparazione</h2>
          {recipe.instructions.length === 0 ? (
            <p className="muted">Nessun passo registrato.</p>
          ) : (
            <ol className="step-list">
              {recipe.instructions.map((step) => (
                <li key={step.stepNumber}>{step.instruction}</li>
              ))}
            </ol>
          )}
        </section>
      </div>
    </article>
  );
}
