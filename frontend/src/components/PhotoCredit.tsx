import { usePhotoCredit } from "../hooks/usePhotoCredit";

/**
 * Attribuzione della foto (richiesta dalle licenze CC BY e CC BY-SA):
 * autore, licenza e link alla pagina di Wikimedia Commons.
 */
export function PhotoCredit({ imageUrl }: { imageUrl: string | null }) {
  const credit = usePhotoCredit(imageUrl);
  if (!credit) return null;

  return (
    <figcaption className="photo-credit">
      Foto:{" "}
      <a href={credit.source} target="_blank" rel="noopener noreferrer">
        {credit.author}
      </a>
      ,{" "}
      {credit.licenseUrl ? (
        <a href={credit.licenseUrl} target="_blank" rel="noopener noreferrer license">
          {credit.license}
        </a>
      ) : (
        credit.license
      )}
      , da Wikimedia Commons
    </figcaption>
  );
}
