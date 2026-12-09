import { useEffect, useState } from "react";
import { apiGet, type DataSource } from "../api/client";

/**
 * Stato di una richiesta GET come unione discriminata: il componente fa uno switch su `status`
 * e TypeScript sa quali campi esistono in ogni ramo (data solo in success/empty, error solo in error).
 */
export type ApiState<T> =
  | { status: "loading" }
  | { status: "error"; error: Error }
  | { status: "empty"; data: T; source: DataSource | null }
  | { status: "success"; data: T; source: DataSource | null };

export type UseApiResult<T> = ApiState<T> & {
  /** Ripete la richiesta (pulsante "Riprova"). */
  reload: () => void;
};

type Settled<T> = Exclude<ApiState<T>, { status: "loading" }>;

/** Lista vuota = stato "empty"; un oggetto singolo non è mai vuoto. */
function isEmpty(data: unknown): boolean {
  return Array.isArray(data) && data.length === 0;
}

/**
 * GET su `path` (relativo a VITE_API_URL) con gestione di caricamento, errore e lista vuota.
 *
 * - Il risultato viene salvato insieme alla "chiave" (path + numero di ricarica) che l'ha prodotto:
 *   se la chiave corrente è diversa siamo in caricamento. Così non serve un setState sincrono
 *   dentro l'effetto e non si mostra mai per un attimo il dato del path precedente.
 * - AbortController annulla la fetch quando il path cambia o il componente si smonta
 *   (in sviluppo StrictMode monta due volte: la prima richiesta viene annullata).
 */
export function useApi<T>(path: string): UseApiResult<T> {
  const [reloadCount, setReloadCount] = useState(0);
  const [result, setResult] = useState<{ key: string; state: Settled<T> } | null>(null);
  const key = `${path}#${reloadCount}`;

  useEffect(() => {
    const controller = new AbortController();

    apiGet<T>(path, controller.signal)
      .then(({ data, source }) => {
        setResult({ key, state: { status: isEmpty(data) ? "empty" : "success", data, source } });
      })
      .catch((err: unknown) => {
        if (controller.signal.aborted) return; // richiesta annullata di proposito: nessun errore
        const error =
          err instanceof TypeError
            ? new Error("Backend non raggiungibile: controlla che il servizio sia avviato.")
            : err instanceof Error
              ? err
              : new Error("Errore sconosciuto");
        setResult({ key, state: { status: "error", error } });
      });

    return () => controller.abort();
  }, [path, key]);

  const reload = () => setReloadCount((n) => n + 1);
  const state: ApiState<T> = result?.key === key ? result.state : { status: "loading" };
  return { ...state, reload };
}
