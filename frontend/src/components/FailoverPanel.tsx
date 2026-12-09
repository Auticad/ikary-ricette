import { useEffect, useState, useTransition } from "react";
import { apiPut, setDataSource } from "../api/client";
import { failoverPath, failoverSimulationPath, type FailoverStatus } from "../api/pantry";
import { useApi } from "../hooks/useApi";
import { DataSourceBadge } from "./DataSourceBadge";

interface FailoverPanelProps {
  /** Chiamata dopo ogni cambio dell'interruttore: la pagina ricarica i dati per mostrarne l'effetto. */
  onToggled: () => void;
}

/** Simulatore di guasto del database principale (stesso comportamento del pannello di fetch-ikary). */
export function FailoverPanel({ onToggled }: FailoverPanelProps) {
  const status = useApi<FailoverStatus>(failoverPath);
  // Dopo un PUT lo stato aggiornato arriva dalla risposta: ha la precedenza su quello letto all'avvio.
  const [updated, setUpdated] = useState<FailoverStatus | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [isPending, startTransition] = useTransition();

  const current = updated ?? (status.status === "success" ? status.data : null);
  const simulated = current?.simulated ?? false;

  // Come showFailoverStatus(): il database attivo dichiarato dal backend aggiorna il badge.
  const activeSource = status.status === "success" ? status.data.activeSource : null;
  useEffect(() => {
    setDataSource(activeSource);
  }, [activeSource]);

  function toggle() {
    startTransition(async () => {
      try {
        const { data } = await apiPut<FailoverStatus>(failoverSimulationPath, {
          primaryDown: !simulated,
        });
        setUpdated(data);
        setDataSource(data.activeSource);
        setError(null);
        onToggled();
      } catch {
        setError("Errore: il backend è raggiungibile?");
      }
    });
  }

  return (
    <section className="failover-panel" aria-label="Simulatore di guasto del database">
      <DataSourceBadge />
      <button
        type="button"
        className={`failover-btn${simulated ? " failover-active" : ""}`}
        onClick={toggle}
        disabled={isPending || current === null}
        aria-pressed={simulated}
      >
        {simulated ? "Ripristina il database principale" : "Simula guasto del database principale"}
      </button>
      {simulated && (
        <p className="failover-note">
          Guasto simulato: le letture arrivano dalla riserva, i salvataggi sono disattivati (risposta
          503).
        </p>
      )}
      {error && (
        <p className="failover-note failover-error" role="alert">
          {error}
        </p>
      )}
    </section>
  );
}
