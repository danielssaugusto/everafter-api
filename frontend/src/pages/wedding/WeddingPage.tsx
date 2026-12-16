import { useQuery } from '@tanstack/react-query';
import { NavLink, Outlet, useOutletContext, useParams } from 'react-router';
import { api } from '../../api/client';
import type { Wedding } from '../../api/types';
import { Loading, QueryError } from '../../components/ui';
import { countdown, formatLongDate, formatTime } from '../../lib/format';

const TABS = [
  { to: '.', label: 'Resumo', end: true },
  { to: 'convidados', label: 'Convidados' },
  { to: 'programacao', label: 'Programação' },
  { to: 'equipe', label: 'Equipe' },
  { to: 'dados', label: 'Dados' },
];

export const useWedding = (): Wedding => useOutletContext<Wedding>();

export default function WeddingPage() {
  const { weddingId } = useParams();
  const wedding = useQuery({
    queryKey: ['weddings', weddingId],
    queryFn: () => api<Wedding>(`/weddings/${weddingId}`),
  });

  if (wedding.isPending) return <Loading />;
  if (wedding.isError) return <QueryError error={wedding.error} retry={() => void wedding.refetch()} />;
  const { title, eventDate, eventTime, venue } = wedding.data;

  return (
    <>
      <header className="wedding-header">
        <h1>{title}</h1>
        <p>{formatLongDate(eventDate)}, às {formatTime(eventTime)}, em {venue}</p>
        <p className="countdown">{countdown(eventDate)}</p>
      </header>
      <nav className="tabs" aria-label="Seções do casamento">
        {TABS.map((tab) => (
          <NavLink key={tab.to} to={tab.to} end={tab.end}>{tab.label}</NavLink>
        ))}
      </nav>
      <Outlet context={wedding.data} />
    </>
  );
}
