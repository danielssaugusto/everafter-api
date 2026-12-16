import { keepPreviousData, useQuery } from '@tanstack/react-query';
import { useDeferredValue, useState } from 'react';
import { useSearchParams } from 'react-router';
import { api } from '../../api/client';
import type { Family, Page } from '../../api/types';
import { Pagination } from '../../components/Pagination';
import { Button, Loading, QueryError, SelectField, TextField } from '../../components/ui';
import { AGE_LABELS, INVITE_LABELS, RSVP_LABELS } from '../../lib/format';
import { FamilyDialog } from './FamilyDialog';
import { InviteDialog } from './InviteDialog';
import { useWedding } from './WeddingPage';

type OpenDialog = { kind: 'create' } | { kind: 'edit' | 'invite'; family: Family } | null;

export default function GuestsTab() {
  const wedding = useWedding();
  const [params, setParams] = useSearchParams();
  const [search, setSearch] = useState('');
  const [page, setPage] = useState(0);
  const [dialog, setDialog] = useState<OpenDialog>(null);
  const deferredSearch = useDeferredValue(search);
  const status = params.get('situacao') ?? '';

  const families = useQuery({
    queryKey: ['weddings', wedding.id, 'families', { search: deferredSearch, status, page }],
    queryFn: () => {
      const query = new URLSearchParams({ search: deferredSearch, page: String(page), ...(status && { status }) });
      return api<Page<Family>>(`/weddings/${wedding.id}/families?${query}`);
    },
    placeholderData: keepPreviousData,
  });

  const closeDialog = () => setDialog(null);

  return (
    <section aria-label="Convidados">
      <div className="toolbar">
        <TextField label="Buscar" type="search" maxLength={100} value={search} placeholder="Família ou convidado"
          onChange={(event) => { setSearch(event.target.value); setPage(0); }} />
        <SelectField label="Situação" value={status}
          onChange={(event) => { setParams(event.target.value ? { situacao: event.target.value } : {}); setPage(0); }}>
          <option value="">Todas</option>
          <option value="PENDING">Falta responder</option>
          <option value="CONFIRMED">Com confirmados</option>
          <option value="REJECTED">Com ausências</option>
        </SelectField>
        <Button onClick={() => setDialog({ kind: 'create' })}>Adicionar família</Button>
      </div>

      {families.isPending && <Loading />}
      {families.isError && <QueryError error={families.error} retry={() => void families.refetch()} />}
      {families.data?.items.length === 0 && (
        <p className="empty">
          {search || status ? 'Nenhuma família corresponde à busca.' : 'Adicione a primeira família para gerar o convite dela.'}
        </p>
      )}

      <ul className="rows">
        {families.data?.items.map((family) => (
          <li key={family.id} className="family">
            <div className="family-info">
              <h2>{family.name}</h2>
              <p className={`invite-status ${family.invite.status.toLowerCase()}`}>{INVITE_LABELS[family.invite.status]}</p>
            </div>
            <ul className="guest-list">
              {family.guests.map((guest) => (
                <li key={guest.id} className={guest.rsvpStatus.toLowerCase()}>
                  <span className="guest-name">{guest.name}</span>
                  <span className="guest-meta">
                    {RSVP_LABELS[guest.rsvpStatus]}
                    {guest.ageGroup !== 'ADULT' && `, ${AGE_LABELS[guest.ageGroup].toLowerCase()}`}
                  </span>
                  {guest.dietaryNotes && <span className="guest-diet">{guest.dietaryNotes}</span>}
                </li>
              ))}
            </ul>
            {family.invite.guestMessage && <blockquote>{family.invite.guestMessage}</blockquote>}
            <div className="actions">
              <Button variant="secondary" aria-label={`Convite de ${family.name}`} onClick={() => setDialog({ kind: 'invite', family })}>Convite</Button>
              <Button variant="quiet" aria-label={`Editar ${family.name}`} onClick={() => setDialog({ kind: 'edit', family })}>Editar</Button>
            </div>
          </li>
        ))}
      </ul>
      {families.data && <Pagination page={page} totalPages={families.data.totalPages} onChange={setPage} />}

      {dialog?.kind === 'create' && (
        <FamilyDialog weddingId={wedding.id} onClose={closeDialog} onCreated={(family) => setDialog({ kind: 'invite', family })} />
      )}
      {dialog?.kind === 'edit' && <FamilyDialog weddingId={wedding.id} family={dialog.family} onClose={closeDialog} />}
      {dialog?.kind === 'invite' && <InviteDialog wedding={wedding} family={dialog.family} onClose={closeDialog} />}
    </section>
  );
}
