import { useActionState } from "react";
import { Navigate, useLocation } from "react-router";
import { ApiError } from "../api/client";
import { useAuth } from "../auth/AuthContext";

function loginErrorMessage(err: unknown): string {
  if (err instanceof ApiError) return err.message; // "detail" del backend: 401, 403, 503
  if (err instanceof TypeError) return "Backend non raggiungibile: controlla che il servizio sia avviato.";
  return "Accesso non riuscito.";
}

/** Indirizzo da cui l'utente è stato rimandato al login (vedi RequireAuth). */
function redirectTarget(state: unknown): string {
  const from =
    state && typeof state === "object" && "from" in state && typeof state.from === "string"
      ? state.from
      : "/";
  return from.startsWith("/login") ? "/" : from;
}

/**
 * Pagina di accesso. Usa le form action di React 19: useActionState gestisce
 * invio, stato "in corso" (isPending) ed errore restituito dall'azione.
 */
export function LoginPage() {
  const { state, login } = useAuth();
  const location = useLocation();

  const [error, submitAction, isPending] = useActionState<string | null, FormData>(
    async (_previous, formData) => {
      const username = String(formData.get("username") ?? "").trim();
      const password = String(formData.get("password") ?? "");
      try {
        await login(username, password);
        return null;
      } catch (err) {
        return loginErrorMessage(err);
      }
    },
    null,
  );

  // Già autenticato (anche subito dopo un login riuscito): si va alla pagina richiesta.
  if (state.status === "authenticated") {
    return <Navigate to={redirectTarget(location.state)} replace />;
  }

  return (
    <main id="main" className="container">
      <title>Accesso · Ikary</title>
      <section className="login-card" aria-labelledby="login-title">
        <p className="brand login-brand">
          <span className="brand-mark" aria-hidden="true">
            IK
          </span>
          Ikary Ricette
        </p>
        <h1 id="login-title">Accedi</h1>

        {error && (
          <p className="form-error" role="alert">
            {error}
          </p>
        )}

        <form action={submitAction}>
          <div className="form-field">
            <label htmlFor="username">Username</label>
            <input
              id="username"
              name="username"
              autoComplete="username"
              required
              autoFocus
              disabled={isPending}
            />
          </div>
          <div className="form-field">
            <label htmlFor="password">Password</label>
            <input
              id="password"
              name="password"
              type="password"
              autoComplete="current-password"
              required
              disabled={isPending}
            />
          </div>
          <button type="submit" className="search-btn login-submit" disabled={isPending}>
            {isPending ? "Accesso in corso…" : "Accedi"}
          </button>
        </form>
      </section>
    </main>
  );
}
