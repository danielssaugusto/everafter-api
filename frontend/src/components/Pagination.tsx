import { Button } from './ui';

export function Pagination({ page, totalPages, onChange }: { page: number; totalPages: number; onChange(page: number): void }) {
  if (totalPages <= 1) return null;
  return (
    <nav className="pagination" aria-label="Páginas">
      <Button variant="secondary" disabled={page === 0} onClick={() => onChange(page - 1)}>Anterior</Button>
      <span>Página {page + 1} de {totalPages}</span>
      <Button variant="secondary" disabled={page + 1 >= totalPages} onClick={() => onChange(page + 1)}>Próxima</Button>
    </nav>
  );
}
