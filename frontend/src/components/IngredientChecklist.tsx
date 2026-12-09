import type { Ingredient } from "../api/pantry";

interface IngredientChecklistProps {
  ingredients: Ingredient[];
  selected: ReadonlySet<number>;
  onToggle: (ingredientId: number) => void;
}

/**
 * Checkbox degli ingredienti (#ingredients_list di fetch-ikary).
 * Componente controllato: lo stato delle spunte vive nel genitore.
 */
export function IngredientChecklist({ ingredients, selected, onToggle }: IngredientChecklistProps) {
  return (
    <fieldset className="ingredients-list">
      <legend className="visually-hidden">Ingredienti in dispensa</legend>
      {ingredients.map((ingredient) => (
        <label key={ingredient.id} className="ingredient">
          <input
            type="checkbox"
            name="ingredient"
            value={ingredient.id}
            checked={selected.has(ingredient.id)}
            onChange={() => onToggle(ingredient.id)}
          />{" "}
          {ingredient.name}
        </label>
      ))}
    </fieldset>
  );
}
