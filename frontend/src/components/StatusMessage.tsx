import type { ReactNode } from "react";

/** Caricamento: role="status" fa annunciare il testo agli screen reader senza interrompere. */
export function Loading({ label = "Caricamento in corso…" }: { label?: string }) {
  return (
    <div className="status" role="status" aria-live="polite">
      <span className="spinner" aria-hidden="true" />
      {label}
    </div>
  );
}

interface ErrorMessageProps {
  error: Error;
  onRetry?: () => void;
}

/** Errore: role="alert" viene letto subito dagli screen reader. */
export function ErrorMessage({ error, onRetry }: ErrorMessageProps) {
  return (
    <div className="status status-error" role="alert">
      <p>
        <strong>Si è verificato un errore.</strong> {error.message}
      </p>
      {onRetry && (
        <button type="button" className="btn" onClick={onRetry}>
          Riprova
        </button>
      )}
    </div>
  );
}

/** Lista vuota (dal backend o dopo un filtro). */
export function EmptyState({ children }: { children: ReactNode }) {
  return (
    <div className="status status-empty" role="status">
      {children}
    </div>
  );
}
