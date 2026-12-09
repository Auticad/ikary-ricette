import { Link, Navigate, Outlet, useLocation } from "react-router";
import { EmptyState, ErrorMessage, Loading } from "../components/StatusMessage";
import { useAuth } from "./AuthContext";

/**
 * Rotte che richiedono il login. Chi non è autenticato va a /login; l'indirizzo richiesto
 * viene passato nello state, così dopo il login si torna lì.
 *
 * Attenzione: è solo comodità per l'interfaccia. La protezione vera è nel backend
 * (SecurityConfig): anche saltando questi controlli le API rispondono 401/403.
 */
export function RequireAuth() {
  const { state, retry } = useAuth();
  const location = useLocation();

  switch (state.status) {
    case "loading":
      return (
        <main className="container">
          <Loading label="Verifica dell'accesso…" />
        </main>
      );
    case "error":
      return (
        <main className="container">
          <ErrorMessage error={state.error} onRetry={retry} />
        </main>
      );
    case "anonymous":
      return <Navigate to="/login" replace state={{ from: location.pathname + location.search }} />;
    case "authenticated":
      return <Outlet />;
  }
}

/** Sezioni riservate al ruolo ADMIN (dispensa, gestione utenti). */
export function RequireAdmin() {
  const { state } = useAuth();
  if (state.status === "authenticated" && state.user.role === "ADMIN") {
    return <Outlet />;
  }
  return (
    <>
      <title>Accesso negato · Ikary</title>
      <h1>Accesso negato</h1>
      <EmptyState>
        Questa sezione è riservata agli amministratori. <Link to="/catalogo">Vai al catalogo</Link>
      </EmptyState>
    </>
  );
}
