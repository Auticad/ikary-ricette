import { useCallback, useEffect, useMemo, useState, type ReactNode } from "react";
import {
  fetchCsrfCookie,
  fetchCurrentUser,
  loginRequest,
  logoutRequest,
} from "../api/auth";
import { ApiError, subscribeUnauthorized } from "../api/client";
import { AuthContext, type AuthContextValue, type AuthState } from "./AuthContext";

function toError(err: unknown): Error {
  if (err instanceof TypeError) {
    return new Error("Backend non raggiungibile: controlla che il servizio sia avviato.");
  }
  return err instanceof Error ? err : new Error("Errore sconosciuto");
}

/**
 * Stato dell'accesso condiviso da tutta l'app.
 * All'avvio: 1) GET /auth/csrf (cookie XSRF-TOKEN)  2) GET /auth/me -> autenticato oppure 401 -> anonimo.
 * La sessione vive nel cookie HttpOnly JSESSIONID: React non vede né salva credenziali o token.
 */
export function AuthProvider({ children }: { children: ReactNode }) {
  const [state, setState] = useState<AuthState>({ status: "loading" });
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    let cancelled = false;
    (async () => {
      try {
        await fetchCsrfCookie();
        const user = await fetchCurrentUser();
        if (!cancelled) setState({ status: "authenticated", user });
      } catch (err) {
        if (cancelled) return;
        if (err instanceof ApiError && err.status === 401) setState({ status: "anonymous" });
        else setState({ status: "error", error: toError(err) });
      }
    })();
    return () => {
      cancelled = true;
    };
  }, [attempt]);

  // Sessione scaduta mentre si usa l'app: qualunque 401 riporta allo stato anonimo (e quindi al login).
  useEffect(
    () =>
      subscribeUnauthorized(() => {
        setState({ status: "anonymous" });
      }),
    [],
  );

  const login = useCallback(async (username: string, password: string) => {
    try {
      await loginRequest(username, password);
    } catch (err) {
      // 403 = cookie CSRF assente o scaduto: lo si rigenera e si riprova una sola volta.
      if (!(err instanceof ApiError && err.status === 403)) throw err;
      await fetchCsrfCookie();
      await loginRequest(username, password);
    }
    // Dopo il login Spring sostituisce il token CSRF: /auth/me restituisce l'utente e il cookie nuovo.
    const user = await fetchCurrentUser();
    setState({ status: "authenticated", user });
  }, []);

  const logout = useCallback(async () => {
    try {
      await logoutRequest();
    } finally {
      setState({ status: "anonymous" });
      // Nuovo cookie XSRF-TOKEN per un eventuale login successivo.
      await fetchCsrfCookie().catch(() => undefined);
    }
  }, []);

  const retry = useCallback(() => {
    setState({ status: "loading" });
    setAttempt((n) => n + 1);
  }, []);

  const value = useMemo<AuthContextValue>(
    () => ({ state, login, logout, retry }),
    [state, login, logout, retry],
  );

  return <AuthContext value={value}>{children}</AuthContext>;
}
