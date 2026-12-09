import { useDataSource } from "../hooks/useDataSource";

/**
 * Quale database ha servito l'ultima lettura (intestazione X-Data-Source).
 * Legge lo store globale del client: si aggiorna da solo dopo ogni risposta, in qualsiasi pagina.
 */
export function DataSourceBadge() {
  const source = useDataSource();

  if (!source) {
    return <span className="source-badge">Database: in attesa dei dati</span>;
  }
  const reserve = source === "RESERVE";
  return (
    <span
      className={`source-badge ${reserve ? "source-reserve" : "source-primary"}`}
      role="status"
      aria-live="polite"
    >
      {reserve
        ? "Dati dalla copia di riserva (altro_db) - sola lettura"
        : "Dati dal database principale (ikary_db, Docker)"}
    </span>
  );
}
