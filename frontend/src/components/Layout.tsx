import { useTransition } from "react";
import { NavLink, Outlet } from "react-router";
import { roleLabel } from "../api/auth";
import { useAuth } from "../auth/AuthContext";

/**
 * Struttura comune: intestazione, contenuto della rotta corrente (Outlet), piè di pagina.
 * Il menu dipende dal ruolo: USER vede chatbot e catalogo, ADMIN anche dispensa e utenti.
 */
export function Layout() {
  const { state, logout } = useAuth();
  const [isLoggingOut, startLogout] = useTransition();
  const user = state.status === "authenticated" ? state.user : null;
  const isAdmin = user?.role === "ADMIN";

  function handleLogout() {
    startLogout(async () => {
      await logout().catch(() => undefined); // in ogni caso la UI torna al login
    });
  }

  return (
    <>
      <a href="#main" className="skip-link">
        Vai al contenuto
      </a>
      <header className="site-header">
        <div className="container header-inner">
          <NavLink to="/" className="brand">
            <span className="brand-mark" aria-hidden="true">
              IK
            </span>
            Ikary Ricette
          </NavLink>
          <nav aria-label="Navigazione principale">
            <NavLink to="/" end className="nav-link">
              Cosa cucino oggi?
            </NavLink>
            <NavLink to="/catalogo" className="nav-link">
              Catalogo
            </NavLink>
            {isAdmin && (
              <>
                <NavLink to="/dispensa" className="nav-link">
                  Dispensa
                </NavLink>
                <NavLink to="/admin/utenti" className="nav-link">
                  Utenti
                </NavLink>
              </>
            )}
          </nav>
          {user && (
            <div className="user-box">
              <span>
                {user.username} <span className="role-tag">{roleLabel[user.role]}</span>
              </span>
              <button
                type="button"
                className="btn btn-ghost"
                onClick={handleLogout}
                disabled={isLoggingOut}
              >
                {isLoggingOut ? "Uscita…" : "Esci"}
              </button>
            </div>
          )}
        </div>
      </header>
      <main id="main" className="container">
        <Outlet />
      </main>
      <footer className="site-footer">
        <div className="container">React 19 · Spring Boot · Spring Security · Spring AI · MySQL 9</div>
      </footer>
    </>
  );
}
