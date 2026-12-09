import { Link } from "react-router";
import { EmptyState } from "../components/StatusMessage";

export function NotFoundPage() {
  return (
    <>
      <title>Pagina non trovata · Ikary</title>
      <h1>Pagina non trovata</h1>
      <EmptyState>
        L'indirizzo richiesto non esiste. <Link to="/">Torna alla pagina iniziale</Link>
      </EmptyState>
    </>
  );
}
