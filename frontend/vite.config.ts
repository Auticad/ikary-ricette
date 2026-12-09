import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

// L'URL del backend NON sta nel codice: arriva da VITE_API_URL (file di ambiente in sviluppo, build arg in Docker).
// In sviluppo conviene VITE_API_URL=/api: il proxy qui sotto inoltra /api al backend, quindi
// frontend e API hanno la stessa origine (come in Docker con Nginx) e i cookie di login funzionano senza CORS.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      "/api": "http://localhost:8082",
    },
  },
});
