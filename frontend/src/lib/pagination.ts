/**
 * Paginazione lato client: le liste (al massimo 50 ricette) arrivano intere dal backend,
 * quindi basta mostrarne una "fetta". Per cambiare il numero di card per pagina modifica solo qui.
 * 9 = 3 righe complete sulla griglia desktop a 3 colonne.
 */
export const RECIPES_PER_PAGE = 9;

export function pageCountFor(totalItems: number, pageSize = RECIPES_PER_PAGE): number {
  return Math.max(1, Math.ceil(totalItems / pageSize));
}

/** Pagina valida tra 1 e pageCount (un "?pagina=99" scritto a mano diventa l'ultima pagina). */
export function clampPage(page: number, pageCount: number): number {
  if (!Number.isFinite(page)) return 1;
  return Math.min(Math.max(1, Math.trunc(page)), pageCount);
}

export function pageSlice<T>(items: readonly T[], page: number, pageSize = RECIPES_PER_PAGE): T[] {
  return items.slice((page - 1) * pageSize, page * pageSize);
}
