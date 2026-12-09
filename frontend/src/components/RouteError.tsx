import { isRouteErrorResponse, Link, useRouteError } from "react-router";

/**
 * Error boundary delle rotte: cattura gli errori di rendering
 * (le chiamate API fallite sono già gestite da useApi e non arrivano qui).
 */
export function RouteError() {
  const error = useRouteError();
  const message = isRouteErrorResponse(error)
    ? `${error.status} ${error.statusText}`
    : error instanceof Error
      ? error.message
      : "Errore imprevisto";

  return (
    <main className="container">
      <title>Errore · Ikary</title>
      <div className="status status-error" role="alert">
        <p>
          <strong>Qualcosa è andato storto.</strong> {message}
        </p>
        <Link to="/">Torna alla pagina iniziale</Link>
      </div>
    </main>
  );
}
