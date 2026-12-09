import type { Ingredient } from "../api/pantry";

interface PantryRecapProps {
  ingredients: Ingredient[];
  selected: ReadonlySet<number>;
  /** La selezione è diversa da quella salvata nel database. */
  dirty: boolean;
  isSaving: boolean;
  canUndo: boolean;
  onRemove: (ingredientId: number) => void;
  onClear: () => void;
  onUndo: () => void;
  onSearch: () => void;
}

/**
 * Riepilogo degli ingredienti spuntati, sopra la lista completa (94 voci):
 * mostra solo quelli scelti, permette di toglierli con un clic, di azzerare tutto
 * (con "Annulla") e di cercare le ricette senza scorrere fino in fondo.
 */
export function PantryRecap({
  ingredients,
  selected,
  dirty,
  isSaving,
  canUndo,
  onRemove,
  onClear,
  onUndo,
  onSearch,
}: PantryRecapProps) {
  // La lista arriva già in ordine alfabetico dal backend: anche il riepilogo lo è.
  const chosen = ingredients.filter((ingredient) => selected.has(ingredient.id));

  return (
    <section className="pantry-recap" aria-labelledby="recap-title">
      <div className="pantry-recap-head">
        <h3 id="recap-title">
          Selezionati{" "}
          <span className="recap-count">
            {chosen.length} di {ingredients.length}
          </span>
        </h3>
        <div className="recap-actions">
          {canUndo && (
            <button type="button" className="link-button" onClick={onUndo}>
              Annulla azzeramento
            </button>
          )}
          <button
            type="button"
            className="btn btn-ghost"
            onClick={onClear}
            disabled={chosen.length === 0 || isSaving}
          >
            Azzera selezione
          </button>
          <button type="button" className="btn" onClick={onSearch} disabled={isSaving}>
            {isSaving ? "Ricerca…" : "Cerca ricette"}
          </button>
        </div>
      </div>

      {chosen.length === 0 ? (
        <p className="muted recap-empty">Nessun ingrediente selezionato.</p>
      ) : (
        <ul className="recap-chips">
          {chosen.map((ingredient) => (
            <li key={ingredient.id}>
              <button
                type="button"
                className="chip"
                onClick={() => onRemove(ingredient.id)}
                aria-label={`Togli ${ingredient.name}`}
              >
                {ingredient.name} <span aria-hidden="true">×</span>
              </button>
            </li>
          ))}
        </ul>
      )}

      {dirty && (
        <p className="recap-dirty" role="status">
          Selezione non ancora salvata: premi «Cerca ricette» per salvarla.
        </p>
      )}
    </section>
  );
}
