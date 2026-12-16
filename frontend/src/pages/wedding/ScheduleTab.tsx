import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { api } from '../../api/client';
import type { ScheduleItem } from '../../api/types';
import { Button, Dialog, FormError, Loading, QueryError, TextField } from '../../components/ui';
import { formatTime } from '../../lib/format';
import { submitTo } from '../../lib/forms';
import { scheduleSchema } from '../../lib/validation';
import { useWedding } from './WeddingPage';

export default function ScheduleTab() {
  const { id: weddingId } = useWedding();
  const [editing, setEditing] = useState<ScheduleItem | 'new' | null>(null);
  const schedule = useQuery({
    queryKey: ['weddings', weddingId, 'schedule'],
    queryFn: () => api<ScheduleItem[]>(`/weddings/${weddingId}/schedule`),
  });

  return (
    <section aria-label="Programação">
      <div className="section-intro">
        <p>Os convidados veem esta programação no convite.</p>
        <Button onClick={() => setEditing('new')}>Adicionar momento</Button>
      </div>
      {schedule.isPending && <Loading />}
      {schedule.isError && <QueryError error={schedule.error} retry={() => void schedule.refetch()} />}
      {schedule.data?.length === 0 && <p className="empty">Nada marcado ainda. Comece pela cerimônia.</p>}
      <ol className="schedule">
        {schedule.data?.map((item) => (
          <li key={item.id}>
            <time>{formatTime(item.startsAt)}</time>
            <div>
              <h2>{item.title}</h2>
              {item.description && <p>{item.description}</p>}
            </div>
            <Button variant="quiet" aria-label={`Editar ${item.title}`} onClick={() => setEditing(item)}>Editar</Button>
          </li>
        ))}
      </ol>
      {editing && (
        <ScheduleDialog weddingId={weddingId} item={editing === 'new' ? undefined : editing} onClose={() => setEditing(null)} />
      )}
    </section>
  );
}

function ScheduleDialog({ weddingId, item, onClose }: { weddingId: string; item?: ScheduleItem; onClose(): void }) {
  const queryClient = useQueryClient();
  const form = useForm({
    resolver: zodResolver(scheduleSchema),
    defaultValues: {
      startsAt: item ? formatTime(item.startsAt) : '',
      title: item?.title ?? '',
      description: item?.description ?? '',
    },
  });
  const { errors, isSubmitting } = form.formState;
  const path = `/weddings/${weddingId}/schedule${item ? `/${item.id}` : ''}`;
  const finish = async () => {
    await queryClient.invalidateQueries({ queryKey: ['weddings', weddingId, 'schedule'] });
    onClose();
  };
  const remove = useMutation({ mutationFn: () => api(path, { method: 'DELETE' }), onSuccess: finish });

  return (
    <Dialog title={item ? 'Editar momento' : 'Adicionar momento'} onClose={onClose}>
      <form
        className="stack"
        noValidate
        onSubmit={submitTo(form, async (values) => {
          await api(path, { method: item ? 'PUT' : 'POST', body: values });
          await finish();
        })}
      >
        <FormError message={errors.root?.message ?? remove.error?.message} />
        <TextField label="Horário" type="time" error={errors.startsAt?.message} {...form.register('startsAt')} />
        <TextField label="O que acontece" placeholder="Cerimônia" error={errors.title?.message} {...form.register('title')} />
        <TextField label="Detalhes (opcional)" error={errors.description?.message} {...form.register('description')} />
        <div className="actions">
          <Button type="submit" busy={isSubmitting}>Salvar momento</Button>
          {item && <Button variant="danger" busy={remove.isPending} onClick={() => remove.mutate()}>Remover momento</Button>}
        </div>
      </form>
    </Dialog>
  );
}
