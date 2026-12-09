/**
 * Client HTTP centralizzato: ogni chiamata al backend passa da qui.
 * L'indirizzo NON è scritto nel codice: arriva da VITE_API_URL, letto da Vite al momento della build.
 */

/** Database che ha fornito i dati (intestazione X-Data-Source del backend). */
export type DataSource = "PRIMARY" | "RESERVE";

export interface ApiResponse<T> {
  data: T;
  /** null se il backend non manda l'intestazione (es. endpoint senza failover). */
  source: DataSource | null;
}

/** Errore HTTP con lo status, per distinguere 404 / 503 / altro nella UI. */
export class ApiError extends Error {
  readonly status: number;

  constructor(status: number, message: string) {
    super(message);
    this.name = "ApiError";
    this.status = status;
  }
}

/** Configurazione mancante: si vede subito nella UI invece di chiamate a "undefined/recipes". */
export class ConfigError extends Error {
  constructor(message: string) {
    super(message);
    this.name = "ConfigError";
  }
}

function baseUrl(): string {
  const url = import.meta.env.VITE_API_URL;
  if (!url) {
    throw new ConfigError(
      "VITE_API_URL non è impostata: definiscila in un file di ambiente Vite o come build arg Docker.",
    );
  }
  return url.replace(/\/+$/, ""); // niente slash finale: i path iniziano già con "/"
}

// ---------------------------------------------------------------------------
// Ultimo database che ha risposto (come showOrigin() di fetch-ikary):
// ogni risposta con X-Data-Source lo aggiorna, il badge lo legge con useSyncExternalStore.
// ---------------------------------------------------------------------------
let currentSource: DataSource | null = null;
const sourceListeners = new Set<() => void>();

export function getDataSource(): DataSource | null {
  return currentSource;
}

export function setDataSource(source: DataSource | null): void {
  if (source === null || source === currentSource) return;
  currentSource = source;
  sourceListeners.forEach((notify) => notify());
}

export function subscribeDataSource(listener: () => void): () => void {
  sourceListeners.add(listener);
  return () => sourceListeners.delete(listener);
}

function readSource(response: Response): DataSource | null {
  const value = response.headers.get("X-Data-Source");
  const source = value === "PRIMARY" || value === "RESERVE" ? value : null;
  setDataSource(source);
  return source;
}

/**
 * Messaggio leggibile da una risposta di errore.
 * Il backend risponde con ProblemDetail (RFC 9457): { status, title, detail }.
 */
async function errorMessage(response: Response): Promise<string> {
  try {
    const body: unknown = await response.json();
    if (body && typeof body === "object" && "detail" in body && typeof body.detail === "string") {
      return body.detail;
    }
  } catch {
    // corpo non JSON (es. pagina di errore del proxy): si usa il messaggio generico
  }
  return `Errore API ${response.status}`;
}

// ---------------------------------------------------------------------------
// Sicurezza (fase 1): sessione + CSRF
// - credentials "include": il browser invia il cookie di sessione JSESSIONID (HttpOnly) a ogni chiamata.
// - CSRF: Spring Security scrive il cookie XSRF-TOKEN (leggibile da JavaScript); per POST/PUT/DELETE
//   il suo valore va rimandato nell'intestazione X-XSRF-TOKEN. Un sito estraneo non può leggere il cookie,
//   quindi non può costruire una richiesta valida.
// - 401 su un endpoint qualsiasi (sessione scaduta): si avvisa AuthProvider, che riporta al login.
// ---------------------------------------------------------------------------
const CSRF_COOKIE = "XSRF-TOKEN";
const CSRF_HEADER = "X-XSRF-TOKEN";
const SAFE_METHODS = new Set(["GET", "HEAD", "OPTIONS"]);

function readCsrfCookie(): string | null {
  const prefix = `${CSRF_COOKIE}=`;
  const cookie = document.cookie.split("; ").find((c) => c.startsWith(prefix));
  return cookie ? decodeURIComponent(cookie.slice(prefix.length)) : null;
}

const unauthorizedListeners = new Set<() => void>();

/** AuthProvider si registra qui: viene chiamato quando il backend risponde 401 (sessione scaduta). */
export function subscribeUnauthorized(listener: () => void): () => void {
  unauthorizedListeners.add(listener);
  return () => unauthorizedListeners.delete(listener);
}

async function request<T>(path: string, init: RequestInit): Promise<ApiResponse<T>> {
  const method = (init.method ?? "GET").toUpperCase();
  const headers = new Headers(init.headers);
  if (!headers.has("Accept")) headers.set("Accept", "application/json");
  if (!SAFE_METHODS.has(method)) {
    const token = readCsrfCookie();
    if (token) headers.set(CSRF_HEADER, token);
  }

  const response = await fetch(`${baseUrl()}${path}`, { ...init, headers, credentials: "include" });
  const source = readSource(response); // anche sulle risposte di errore, come getJson() di fetch-ikary
  if (!response.ok) {
    // Gli endpoint /auth/* gestiscono il 401 da soli (es. password errata non è "sessione scaduta").
    if (response.status === 401 && !path.startsWith("/auth/")) {
      unauthorizedListeners.forEach((notify) => notify());
    }
    throw new ApiError(response.status, await errorMessage(response));
  }
  if (response.status === 204) {
    return { data: undefined as T, source }; // nessun corpo (es. login, logout)
  }
  return { data: (await response.json()) as T, source };
}

export function apiGet<T>(path: string, signal?: AbortSignal): Promise<ApiResponse<T>> {
  return request<T>(path, { signal });
}

/** PUT con corpo JSON. Il backend risponde 503 se il primario è giù (riserva in sola lettura). */
export function apiPut<T>(path: string, body: unknown): Promise<ApiResponse<T>> {
  return request<T>(path, {
    method: "PUT",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(body),
  });
}

/** POST con corpo JSON (opzionale). */
export function apiPost<T>(path: string, body?: unknown): Promise<ApiResponse<T>> {
  return request<T>(path, {
    method: "POST",
    ...(body === undefined
      ? {}
      : { headers: { "Content-Type": "application/json" }, body: JSON.stringify(body) }),
  });
}

/** DELETE (es. nuova conversazione del chatbot). */
export function apiDelete<T>(path: string): Promise<ApiResponse<T>> {
  return request<T>(path, { method: "DELETE" });
}

/** POST come form HTML (application/x-www-form-urlencoded): è il formato atteso dal login di Spring Security. */
export function apiPostForm<T>(path: string, form: URLSearchParams): Promise<ApiResponse<T>> {
  return request<T>(path, { method: "POST", body: form });
}
