import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { Link } from 'react-router';
import { api } from '../api/client';
import type { Notification, Page } from '../api/types';
import { Pagination } from '../components/Pagination';
import { Button, Loading, QueryError } from '../components/ui';
import { formatDateTime } from '../lib/format';

export default function NotificationsPage() {
  const [page, setPage] = useState(0);
  const queryClient = useQueryClient();
  const notifications = useQuery({
    queryKey: ['notifications', 'list', page],
    queryFn: () => api<Page<Notification>>(`/notifications?page=${page}`),
  });
  const markAll = useMutation({
    mutationFn: () => api('/notifications/read-all', { method: 'POST' }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ['notifications'] }),
  });

  return (
    <>
      <header className="page-header">
        <h1>Avisos</h1>
        {notifications.data?.items.some((item) => !item.read) && (
          <Button variant="secondary" busy={markAll.isPending} onClick={() => markAll.mutate()}>Marcar tudo como lido</Button>
        )}
      </header>
      {notifications.isPending && <Loading />}
      {notifications.isError && <QueryError error={notifications.error} retry={() => void notifications.refetch()} />}
      {notifications.data?.items.length === 0 && (
        <p className="empty">Nenhum aviso ainda. Quando uma família responder ao convite, você vê aqui.</p>
      )}
      <ul className="rows">
        {notifications.data?.items.map((item) => (
          <li key={item.id} className={item.read ? 'notification' : 'notification unread'}>
            <div>
              <h2>{item.title}</h2>
              <p>{item.message}</p>
              <time dateTime={item.createdAt}>{formatDateTime(item.createdAt)}</time>
            </div>
            {item.weddingId && <Link to={`/app/casamentos/${item.weddingId}`}>Ver casamento</Link>}
          </li>
        ))}
      </ul>
      {notifications.data && <Pagination page={page} totalPages={notifications.data.totalPages} onChange={setPage} />}
    </>
  );
}
