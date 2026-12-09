import { useActionState } from "react";
import { adminUsersPath, roleLabel, type AppUser, type Role, type UserCreateRequest } from "../api/auth";
import { apiPost } from "../api/client";
import { DataSourceBadge } from "../components/DataSourceBadge";
import { EmptyState, ErrorMessage, Loading } from "../components/StatusMessage";
import { useApi, type UseApiResult } from "../hooks/useApi";

type FormState =
  | { status: "idle" }
  | { status: "ok"; message: string }
  // In caso di errore si conservano username e ruolo: React azzera il form dopo ogni azione
  // e i campi ripartono da defaultValue.
  | { status: "error"; message: string; username: string; role: Role };

const dateFormat = new Intl.DateTimeFormat("it-IT", { dateStyle: "short", timeStyle: "short" });

/** Gestione utenti (solo ADMIN): elenco e creazione. Le regole di accesso stanno nel backend. */
export function UsersPage() {
  const users = useApi<AppUser[]>(adminUsersPath);

  const [formState, submitAction, isPending] = useActionState<FormState, FormData>(
    async (_previous, formData) => {
      const request: UserCreateRequest = {
        username: String(formData.get("username") ?? "").trim(),
        password: String(formData.get("password") ?? ""),
        role: formData.get("role") === "ADMIN" ? "ADMIN" : "USER",
      };
      try {
        const { data } = await apiPost<AppUser>(adminUsersPath, request);
        users.reload();
        return {
          status: "ok",
          message: `Utente "${data.username}" creato con ruolo ${roleLabel[data.role]}.`,
        };
      } catch (err) {
        return {
          status: "error",
          message: err instanceof Error ? err.message : "Errore sconosciuto",
          username: request.username,
          role: request.role,
        };
      }
    },
    { status: "idle" },
  );

  const defaults = formState.status === "error" ? formState : { username: "", role: "USER" as Role };

  return (
    <>
      <title>Utenti · Ikary</title>
      <div className="page-head">
        <h1>Utenti</h1>
        {(users.status === "success" || users.status === "empty") && <DataSourceBadge />}
      </div>

      <section aria-labelledby="new-user-title" className="panel">
        <h2 id="new-user-title">Nuovo utente</h2>
        {formState.status === "ok" && (
          <p className="form-ok" role="status">
            {formState.message}
          </p>
        )}
        {formState.status === "error" && (
          <p className="form-error" role="alert">
            {formState.message}
          </p>
        )}

        <form action={submitAction} className="user-form">
          <div className="form-field">
            <label htmlFor="new-username">Username</label>
            <input
              id="new-username"
              name="username"
              defaultValue={defaults.username}
              required
              minLength={3}
              maxLength={50}
              pattern="[A-Za-z0-9._\-]{3,50}"
              autoComplete="off"
              aria-describedby="new-username-hint"
              disabled={isPending}
            />
            <p id="new-username-hint" className="form-hint">
              3-50 caratteri: lettere, numeri, punto, trattino, underscore.
            </p>
          </div>
          <div className="form-field">
            <label htmlFor="new-password">Password</label>
            <input
              id="new-password"
              name="password"
              type="password"
              required
              minLength={8}
              maxLength={72}
              autoComplete="new-password"
              aria-describedby="new-password-hint"
              disabled={isPending}
            />
            <p id="new-password-hint" className="form-hint">
              Da 8 a 72 caratteri.
            </p>
          </div>
          <div className="form-field">
            <label htmlFor="new-role">Ruolo</label>
            <select id="new-role" name="role" defaultValue={defaults.role} disabled={isPending}>
              <option value="USER">{roleLabel.USER} (solo consultazione)</option>
              <option value="ADMIN">{roleLabel.ADMIN}</option>
            </select>
          </div>
          <button type="submit" className="search-btn" disabled={isPending}>
            {isPending ? "Creazione…" : "Crea utente"}
          </button>
        </form>
      </section>

      <h2>Utenti registrati</h2>
      <UsersTable state={users} />
    </>
  );
}

function UsersTable({ state }: { state: UseApiResult<AppUser[]> }) {
  switch (state.status) {
    case "loading":
      return <Loading label="Caricamento utenti…" />;
    case "error":
      return <ErrorMessage error={state.error} onRetry={state.reload} />;
    case "empty":
      return <EmptyState>Nessun utente registrato.</EmptyState>;
    case "success":
      return (
        <table className="users-table">
          <thead>
            <tr>
              <th scope="col">Username</th>
              <th scope="col">Ruolo</th>
              <th scope="col">Stato</th>
              <th scope="col">Creato il</th>
            </tr>
          </thead>
          <tbody>
            {state.data.map((user) => (
              <tr key={user.id}>
                <td>{user.username}</td>
                <td>
                  <span className="role-tag">{roleLabel[user.role]}</span>
                </td>
                <td>{user.enabled ? "Attivo" : "Disattivato"}</td>
                <td>{dateFormat.format(new Date(user.createdAt))}</td>
              </tr>
            ))}
          </tbody>
        </table>
      );
  }
}
