import { useMutation, useQuery } from '@tanstack/react-query';
import { Link } from 'react-router';
import { api, apiBlob } from '../../api/client';
import type { Summary } from '../../api/types';
import { Bloom } from '../../components/Bloom';
import { Button, FormError, Loading, QueryError } from '../../components/ui';
import { downloadBlob } from '../../lib/download';
import { formatDate, plural } from '../../lib/format';
import { useWedding } from './WeddingPage';

export default function OverviewTab() {
  const wedding = useWedding();
  const summary = useQuery({
    queryKey: ['weddings', wedding.id, 'summary'],
    queryFn: () => api<Summary>(`/weddings/${wedding.id}/summary`),
  });
  const exportCsv = useMutation({
    mutationFn: () => apiBlob(`/weddings/${wedding.id}/guests.csv`),
    onSuccess: (blob) => downloadBlob(blob, 'convidados.csv'),
  });

  if (summary.isPending) return <Loading />;
  if (summary.isError) return <QueryError error={summary.error} retry={() => void summary.refetch()} />;
  const data = summary.data;

  if (data.guests === 0) {
    return (
      <div className="empty">
        <p>A lista está vazia. Adicione a primeira família para gerar o convite dela.</p>
        <Link to="convidados" className="button primary">Adicionar convidados</Link>
      </div>
    );
  }

  return (
    <section className="overview" aria-label="Resumo das respostas">
      <Bloom confirmed={data.confirmed} pending={data.pending} rejected={data.rejected} className="overview-bloom" />
      <div className="stack">
        <h2>{data.confirmed === 1 ? '1 pessoa confirmou' : `${data.confirmed} pessoas confirmaram`}</h2>
        <p>
          De {plural(data.guests, 'convidado', 'convidados')} em {plural(data.families, 'família', 'famílias')}. As
          respostas são aceitas até {formatDate(wedding.rsvpDeadline)}.
        </p>
        <dl className="legend">
          <div className="confirmed"><dt>Vão</dt><dd>{data.confirmed}</dd></div>
          <div className="pending"><dt>Sem resposta</dt><dd>{data.pending}</dd></div>
          <div className="rejected"><dt>Não vão</dt><dd>{data.rejected}</dd></div>
        </dl>
        <p>
          Para o buffet: {plural(data.confirmedAdults, 'adulto', 'adultos')},{' '}
          {plural(data.confirmedChildren, 'criança', 'crianças')} e {plural(data.confirmedBabies, 'bebê', 'bebês')}.
        </p>
        <FormError message={exportCsv.error?.message} />
        <div className="actions">
          {data.pending > 0 && <Link to="convidados?situacao=PENDING" className="button primary">Ver quem falta responder</Link>}
          <Button variant="secondary" busy={exportCsv.isPending} onClick={() => exportCsv.mutate()}>Baixar lista em CSV</Button>
        </div>
      </div>
    </section>
  );
}
