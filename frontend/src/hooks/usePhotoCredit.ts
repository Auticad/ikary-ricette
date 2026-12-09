import { useEffect, useState } from "react";

/** Voce di public/images/ricette/crediti.json (generato insieme a CREDITI-FOTO.md). */
export interface PhotoCredit {
  recipe: string;
  author: string;
  license: string;
  /** Vuoto per le foto in pubblico dominio. */
  licenseUrl: string;
  /** Pagina del file su Wikimedia Commons. */
  source: string;
  title: string;
}

type Credits = Record<string, PhotoCredit>;

// Il file è statico (servito dal frontend, non dal backend): si scarica una sola volta per sessione.
let creditsPromise: Promise<Credits> | null = null;

async function fetchCredits(): Promise<Credits> {
  try {
    const response = await fetch(`${import.meta.env.BASE_URL}images/ricette/crediti.json`);
    return response.ok ? ((await response.json()) as Credits) : {};
  } catch {
    return {}; // senza crediti la pagina funziona comunque
  }
}

/** Autore e licenza della foto indicata da imageUrl (es. "/images/ricette/pancake.jpg"). */
export function usePhotoCredit(imageUrl: string | null): PhotoCredit | null {
  const [credits, setCredits] = useState<Credits | null>(null);

  useEffect(() => {
    let active = true;
    creditsPromise ??= fetchCredits();
    void creditsPromise.then((loaded) => {
      if (active) setCredits(loaded);
    });
    return () => {
      active = false;
    };
  }, []);

  if (!imageUrl || !credits) return null;
  const fileName = imageUrl.split("/").pop() ?? "";
  return credits[fileName] ?? null;
}
