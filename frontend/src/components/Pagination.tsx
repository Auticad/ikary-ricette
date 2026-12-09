interface PaginationProps {
  page: number;
  pageCount: number;
  totalItems: number;
  pageSize: number;
  onPageChange: (page: number) => void;
  /** Nome della navigazione per gli screen reader, es. "Pagine del catalogo". */
  label: string;
}

/** Numeri di pagina con precedente/successiva. Non mostra nulla se c'è una sola pagina. */
export function Pagination({ page, pageCount, totalItems, pageSize, onPageChange, label }: PaginationProps) {
  if (pageCount <= 1) return null;

  const first = (page - 1) * pageSize + 1;
  const last = Math.min(page * pageSize, totalItems);
  const pages = Array.from({ length: pageCount }, (_, i) => i + 1);

  return (
    <nav className="pagination" aria-label={label}>
      <p className="pagination-info">
        {first}–{last} di {totalItems}
      </p>
      <ul>
        <li>
          <button
            type="button"
            className="page-btn"
            onClick={() => onPageChange(page - 1)}
            disabled={page === 1}
            aria-label="Pagina precedente"
          >
            ‹
          </button>
        </li>
        {pages.map((n) => (
          <li key={n}>
            <button
              type="button"
              className="page-btn"
              onClick={() => onPageChange(n)}
              aria-current={n === page ? "page" : undefined}
              aria-label={`Pagina ${n}`}
            >
              {n}
            </button>
          </li>
        ))}
        <li>
          <button
            type="button"
            className="page-btn"
            onClick={() => onPageChange(page + 1)}
            disabled={page === pageCount}
            aria-label="Pagina successiva"
          >
            ›
          </button>
        </li>
      </ul>
    </nav>
  );
}
