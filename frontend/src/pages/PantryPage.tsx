import { useState, useTransition } from "react";
import { ApiError, apiPut } from "../api/client";
import {
  customersPath,
  ingredientsPath,
  pantryPath,
  suggestionsPath,
  type Customer,
  type Ingredient,
  type RecipeSuggestion,
} from "../api/pantry";
import { CustomerSelect } from "../components/CustomerSelect";
import { FailoverPanel } from "../components/FailoverPanel";
import { IngredientChecklist } from "../components/IngredientChecklist";
import { Pagination } from "../components/Pagination";
import { PantryRecap } from "../components/PantryRecap";
import { ErrorMessage, Loading } from "../components/StatusMessage";
import { SuggestionCard } from "../components/SuggestionCard";
import { useApi, type UseApiResult } from "../hooks/useApi";
import { clampPage, pageCountFor, pageSlice, RECIPES_PER_PAGE } from "../lib/pagination";

const READ_ONLY_NOTICE =
  "Database principale non disponibile: la dispensa NON è stata salvata (la riserva è in sola lettura). " +
  "Qui sotto i suggerimenti per la dispensa già salvata.";

/**
 * Dispensa (solo ADMIN) - ex pagina "Cosa cucino oggi?", versione React di backend/fetch-ikary.
 * 1) clienti e ingredienti in parallelo  2) dispensa del cliente -> checkbox spuntate
 * 3) "Cerca ricette": PUT dispensa e ricarica suggerimenti  4) card con "Come si prepara"
 */
export function PantryPage() {
  // Le due useApi partono insieme: equivalente del Promise.all di fetch-ikary.
  const customers = useApi<Customer[]>(customersPath);
  const ingredients = useApi<Ingredient[]>(ingredientsPath);

  const [selectedCustomerId, setSelectedCustomerId] = useState<number | null>(null);
  const [readOnlyNotice, setReadOnlyNotice] = useState<string | null>(null);
  // Cambia dopo ogni clic sul simulatore: rimonta la sezione cliente e ricarica dispensa e ricette.
  const [reloadKey, setReloadKey] = useState(0);

  function handleFailoverToggled() {
    setReadOnlyNotice(null);
    setReloadKey((n) => n + 1);
  }

  function renderCustomerArea() {
    if (customers.status === "loading" || ingredients.status === "loading") {
      return <Loading label="Caricamento clienti e ingredienti…" />;
    }
    if (customers.status === "error") {
      return <ErrorMessage error={customers.error} onRetry={customers.reload} />;
    }
    if (ingredients.status === "error") {
      return <ErrorMessage error={ingredients.error} onRetry={ingredients.reload} />;
    }
    if (customers.status === "empty") {
      return <p className="message">Nessun cliente presente nel database.</p>;
    }

    // Il primo cliente è già selezionato, come nel menu di fetch-ikary.
    const customerId = selectedCustomerId ?? customers.data[0]!.id;
    return (
      <>
        <CustomerSelect
          customers={customers.data}
          value={customerId}
          onChange={setSelectedCustomerId}
        />
        {/* key: cambiando cliente (o dopo il simulatore) lo stato delle spunte riparte da zero */}
        <CustomerPantry
          key={`${customerId}#${reloadKey}`}
          customerId={customerId}
          ingredients={ingredients.data}
          onReadOnly={setReadOnlyNotice}
        />
      </>
    );
  }

  return (
    <>
      <title>Dispensa · Ikary</title>
      <h1>Dispensa</h1>

      <FailoverPanel onToggled={handleFailoverToggled} />
      {readOnlyNotice && (
        <p className="readonly-notice" role="alert">
          {readOnlyNotice}
        </p>
      )}

      <p>
        Seleziona gli ingredienti che hai in casa e premi <strong>Cerca ricette</strong>.
      </p>

      {renderCustomerArea()}
    </>
  );
}

interface CustomerPantryProps {
  customerId: number;
  ingredients: Ingredient[];
  onReadOnly: (notice: string | null) => void;
}

/** Dispensa del cliente: prima carica gli ingredienti già salvati, poi mostra l'editor. */
function CustomerPantry({ customerId, ingredients, onReadOnly }: CustomerPantryProps) {
  const pantry = useApi<Ingredient[]>(pantryPath(customerId));

  switch (pantry.status) {
    case "loading":
      return <Loading label="Caricamento dispensa…" />;
    case "error":
      return <ErrorMessage error={pantry.error} onRetry={pantry.reload} />;
    case "empty":
    case "success":
      return (
        <PantryEditor
          customerId={customerId}
          ingredients={ingredients}
          initialSelected={pantry.data.map((item) => item.id)}
          onReadOnly={onReadOnly}
        />
      );
  }
}

interface PantryEditorProps {
  customerId: number;
  ingredients: Ingredient[];
  initialSelected: number[];
  onReadOnly: (notice: string | null) => void;
}

function PantryEditor({ customerId, ingredients, initialSelected, onReadOnly }: PantryEditorProps) {
  // Lo stato iniziale arriva dalla dispensa salvata: il componente viene montato solo dopo averla letta.
  const [selected, setSelected] = useState<ReadonlySet<number>>(() => new Set(initialSelected));
  // Ultima selezione salvata nel database: serve a segnalare le modifiche non ancora salvate.
  const [saved, setSaved] = useState<ReadonlySet<number>>(() => new Set(initialSelected));
  // Selezione prima di "Azzera": permette di annullare l'azzeramento finché non si salva o si modifica.
  const [beforeClear, setBeforeClear] = useState<ReadonlySet<number> | null>(null);
  // Cambia a ogni ricerca: rimonta la lista dei suggerimenti, che riparte dalla pagina 1.
  const [searchCount, setSearchCount] = useState(0);
  const [saveError, setSaveError] = useState<string | null>(null);
  const [isSaving, startSaving] = useTransition();
  const suggestions = useApi<RecipeSuggestion[]>(suggestionsPath(customerId));

  const dirty = !sameSet(selected, saved);

  function toggleIngredient(id: number) {
    setBeforeClear(null);
    setSelected((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  }

  function clearSelection() {
    if (selected.size === 0) return;
    setBeforeClear(selected);
    setSelected(new Set());
  }

  function undoClear() {
    if (beforeClear) setSelected(beforeClear);
    setBeforeClear(null);
  }

  /** "Cerca ricette": salva la dispensa, poi ricarica i suggerimenti (anche se il salvataggio dà 503). */
  function handleSearch() {
    const toSave = selected;
    startSaving(async () => {
      try {
        await apiPut<Ingredient[]>(pantryPath(customerId), { ingredientIds: [...toSave] });
        setSaved(toSave);
        setBeforeClear(null);
        onReadOnly(null);
        setSaveError(null);
      } catch (err) {
        if (err instanceof ApiError && err.status === 503) {
          onReadOnly(READ_ONLY_NOTICE);
        } else {
          setSaveError("Errore nel salvataggio degli ingredienti.");
          return;
        }
      }
      setSearchCount((n) => n + 1);
      suggestions.reload();
    });
  }

  return (
    <>
      <h2>I tuoi ingredienti</h2>
      <PantryRecap
        ingredients={ingredients}
        selected={selected}
        dirty={dirty}
        isSaving={isSaving}
        canUndo={beforeClear !== null}
        onRemove={toggleIngredient}
        onClear={clearSelection}
        onUndo={undoClear}
        onSearch={handleSearch}
      />
      <IngredientChecklist ingredients={ingredients} selected={selected} onToggle={toggleIngredient} />
      <button type="button" className="search-btn" onClick={handleSearch} disabled={isSaving}>
        🔍 {isSaving ? "Ricerca in corso…" : "Cerca ricette"}
      </button>

      <h2 id="suggestions-title">Ricette che puoi preparare</h2>
      <Suggestions key={searchCount} state={suggestions} saveError={saveError} />
    </>
  );
}

function sameSet(a: ReadonlySet<number>, b: ReadonlySet<number>): boolean {
  if (a.size !== b.size) return false;
  for (const value of a) if (!b.has(value)) return false;
  return true;
}

function Suggestions({
  state,
  saveError,
}: {
  state: UseApiResult<RecipeSuggestion[]>;
  saveError: string | null;
}) {
  const [page, setPage] = useState(1);

  function changePage(next: number) {
    setPage(next);
    document.getElementById("suggestions-title")?.scrollIntoView({ block: "start" });
  }

  if (saveError) {
    return (
      <p className="message" role="alert">
        {saveError}
      </p>
    );
  }
  switch (state.status) {
    case "loading":
      return <Loading label="Caricamento ricette…" />;
    case "error":
      return (
        <p className="message" role="alert">
          Errore nel caricamento delle ricette.{" "}
          <button type="button" className="link-button" onClick={state.reload}>
            Riprova
          </button>
        </p>
      );
    case "empty":
      return (
        <p className="message">Nessuna ricetta trovata: prova a selezionare altri ingredienti.</p>
      );
    case "success": {
      const pageCount = pageCountFor(state.data.length);
      const current = clampPage(page, pageCount);
      return (
        <>
          <p className="message" role="status">
            Trovate {state.data.length} ricette.
          </p>
          <div className="recipes-list">
            {pageSlice(state.data, current).map((recipe) => (
              <SuggestionCard key={recipe.recipeId} recipe={recipe} />
            ))}
          </div>
          <Pagination
            page={current}
            pageCount={pageCount}
            totalItems={state.data.length}
            pageSize={RECIPES_PER_PAGE}
            onPageChange={changePage}
            label="Pagine delle ricette suggerite"
          />
        </>
      );
    }
  }
}
