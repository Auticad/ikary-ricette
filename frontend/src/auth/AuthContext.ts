import { createContext, useContext } from "react";
import type { CurrentUser } from "../api/auth";

/** Stato dell'accesso come unione discriminata, sullo stesso modello di useApi. */
export type AuthState =
  | { status: "loading" }
  | { status: "anonymous" }
  | { status: "authenticated"; user: CurrentUser }
  | { status: "error"; error: Error };

export interface AuthContextValue {
  state: AuthState;
  /** Rifiuta con ApiError se le credenziali sono sbagliate o il backend non risponde. */
  login: (username: string, password: string) => Promise<void>;
  logout: () => Promise<void>;
  /** Ripete la verifica iniziale della sessione (dopo un errore di rete). */
  retry: () => void;
}

export const AuthContext = createContext<AuthContextValue | null>(null);

export function useAuth(): AuthContextValue {
  const value = useContext(AuthContext);
  if (!value) throw new Error("useAuth va usato dentro <AuthProvider>");
  return value;
}
