/// <reference types="vite/client" />

interface ImportMetaEnv {
  /** URL base delle API REST del backend, es. "/api" (Docker) o "http://host:8082/api" (sviluppo). */
  readonly VITE_API_URL?: string;
}

interface ImportMeta {
  readonly env: ImportMetaEnv;
}
