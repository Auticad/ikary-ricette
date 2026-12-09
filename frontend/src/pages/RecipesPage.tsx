import { useDeferredValue, useState } from "react";
import { useSearchParams } from "react-router";
import {
  COURSE_ORDER,
  parseCourse,
  recipesPath,
  type Course,
  type RecipeSummary,
} from "../api/recipes";
import { CourseFilter } from "../components/CourseFilter";
import { DataSourceBadge } from "../components/DataSourceBadge";
import { Pagination } from "../components/Pagination";
import { RecipeGrid } from "../components/RecipeGrid";
import { EmptyState, ErrorMessage, Loading } from "../components/StatusMessage";
import { useApi } from "../hooks/useApi";
import { clampPage, pageCountFor, pageSlice, RECIPES_PER_PAGE } from "../lib/pagination";

/** Catalogo: GET /api/recipes, con filtro testuale lato client. */
export function RecipesPage() {
  const recipes = useApi<RecipeSummary[]>(recipesPath);
  const [query, setQuery] = useState("");
  // Il filtro usa il valore "differito": la casella resta reattiva mentre la griglia si aggiorna.
  const deferredQuery = useDeferredValue(query);
  // Pagina corrente nell'URL (?pagina=2): il tasto Indietro del browser e il refresh la conservano.
  const [searchParams, setSearchParams] = useSearchParams();
  const requestedPage = Number(searchParams.get("pagina") ?? "1");
  // Tipo di piatto nell'URL (?tipo=primo): si può condividere il link a una sezione del catalogo.
  const course = parseCourse(searchParams.get("tipo"));

  /** Cambiando tipo si riparte dalla prima pagina. */
  function selectCourse(next: Course | null) {
    setSearchParams((prev) => {
      const params = new URLSearchParams(prev);
      params.delete("pagina");
      if (next) params.set("tipo", next.toLowerCase());
      else params.delete("tipo");
      return params;
    });
  }

  function goToPage(page: number) {
    setSearchParams((prev) => {
      const next = new URLSearchParams(prev);
      if (page <= 1) next.delete("pagina");
      else next.set("pagina", String(page));
      return next;
    });
    document.getElementById("recipe-results")?.scrollIntoView({ block: "start" });
  }

  /** Cambiando la ricerca si riparte dalla prima pagina. */
  function changeQuery(value: string) {
    setQuery(value);
    if (searchParams.has("pagina")) {
      setSearchParams(
        (prev) => {
          const next = new URLSearchParams(prev);
          next.delete("pagina");
          return next;
        },
        { replace: true },
      );
    }
  }

  return (
    <>
      {/* React 19: <title> nel componente viene spostato automaticamente in <head> */}
      <title>Catalogo ricette · Ikary</title>

      <div className="page-head">
        <div>
          <h1>Catalogo ricette</h1>
          {recipes.status === "success" && (
            <p className="muted">{recipes.data.length} ricette disponibili</p>
          )}
        </div>
        {(recipes.status === "success" || recipes.status === "empty") && <DataSourceBadge />}
      </div>

      {(() => {
        switch (recipes.status) {
          case "loading":
            return <Loading label="Caricamento ricette…" />;
          case "error":
            return <ErrorMessage error={recipes.error} onRetry={recipes.reload} />;
          case "empty":
            return (
              <EmptyState>
                Nessuna ricetta nel database. Il catalogo si popola all'avvio del backend.
              </EmptyState>
            );
          case "success": {
            const matching = filterRecipes(recipes.data, deferredQuery);
            const counts = countByCourse(matching);
            const filtered = course ? matching.filter((r) => r.course === course) : matching;
            const pageCount = pageCountFor(filtered.length);
            const page = clampPage(requestedPage, pageCount);
            return (
              <>
                <div className="toolbar">
                  <label htmlFor="recipe-search" className="visually-hidden">
                    Cerca per nome o cucina
                  </label>
                  <input
                    id="recipe-search"
                    type="search"
                    className="search-input"
                    placeholder="Cerca per nome o cucina…"
                    value={query}
                    onChange={(e) => changeQuery(e.target.value)}
                  />
                </div>
                <CourseFilter
                  value={course}
                  counts={counts}
                  total={matching.length}
                  onChange={selectCourse}
                />
                {filtered.length === 0 ? (
                  <EmptyState>
                    Nessuna ricetta corrisponde ai filtri scelti.{" "}
                    <button
                      type="button"
                      className="link-button"
                      onClick={() => {
                        changeQuery("");
                        selectCourse(null);
                      }}
                    >
                      Mostra tutte le ricette
                    </button>
                  </EmptyState>
                ) : (
                  <div id="recipe-results" style={{ opacity: query !== deferredQuery ? 0.6 : 1 }}>
                    <RecipeGrid recipes={pageSlice(filtered, page)} />
                    <Pagination
                      page={page}
                      pageCount={pageCount}
                      totalItems={filtered.length}
                      pageSize={RECIPES_PER_PAGE}
                      onPageChange={goToPage}
                      label="Pagine del catalogo"
                    />
                  </div>
                )}
              </>
            );
          }
        }
      })()}
    </>
  );
}

function filterRecipes(recipes: RecipeSummary[], query: string): RecipeSummary[] {
  const q = query.trim().toLocaleLowerCase("it");
  if (!q) return recipes;
  return recipes.filter(
    (r) =>
      r.name.toLocaleLowerCase("it").includes(q) || r.cuisine.toLocaleLowerCase("it").includes(q),
  );
}

function countByCourse(recipes: RecipeSummary[]): Record<Course, number> {
  const counts = Object.fromEntries(COURSE_ORDER.map((c) => [c, 0])) as Record<Course, number>;
  for (const recipe of recipes) {
    if (recipe.course) counts[recipe.course] += 1;
  }
  return counts;
}
