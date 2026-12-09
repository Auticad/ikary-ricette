import { useSyncExternalStore } from "react";
import { getDataSource, subscribeDataSource, type DataSource } from "../api/client";

/** Database che ha servito l'ultima risposta (PRIMARY / RESERVE), null finché non arriva nulla. */
export function useDataSource(): DataSource | null {
  return useSyncExternalStore(subscribeDataSource, getDataSource);
}
