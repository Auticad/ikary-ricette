import { useState } from "react";

interface RecipeImageProps {
  src: string | null;
  alt: string;
  className?: string;
}

/** Immagine con caricamento lazy; se manca o non si carica mostra un segnaposto. */
export function RecipeImage({ src, alt, className = "recipe-image" }: RecipeImageProps) {
  const [failed, setFailed] = useState(false);

  if (!src || failed) {
    return (
      <div className={`${className} recipe-image-placeholder`} aria-hidden="true">
        🍽️
      </div>
    );
  }
  return (
    <img
      className={className}
      src={src}
      alt={alt}
      loading="lazy"
      decoding="async"
      onError={() => setFailed(true)}
    />
  );
}
