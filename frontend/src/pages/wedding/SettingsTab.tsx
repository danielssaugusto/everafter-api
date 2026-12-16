import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { useNavigate } from 'react-router';
import { api } from '../../api/client';
import type { Wedding } from '../../api/types';
import { Button, ConfirmDialog, FormError, Notice } from '../../components/ui';
import { WeddingFields } from '../../components/WeddingFields';
import { formatTime } from '../../lib/format';
import { submitTo } from '../../lib/forms';
import { weddingSchema } from '../../lib/validation';
import { useWedding } from './WeddingPage';

export default function SettingsTab() {
  const wedding = useWedding();
  const queryClient = useQueryClient();
  const form = useForm({
    resolver: zodResolver(weddingSchema),
    disabled: !wedding.canAdminister,
    defaultValues: {
      title: wedding.title,
      eventDate: wedding.eventDate,
      eventTime: formatTime(wedding.eventTime),
      venue: wedding.venue,
      address: wedding.address ?? '',
      welcomeText: wedding.welcomeText ?? '',
      rsvpDeadline: wedding.rsvpDeadline,
    },
  });
  const { errors, isSubmitting, isSubmitSuccessful } = form.formState;

  return (
    <section className="narrow" aria-label="Dados do casamento">
      <form
        className="stack"
        noValidate
        onSubmit={submitTo(form, async (values) => {
          await api<Wedding>(`/weddings/${wedding.id}`, { method: 'PUT', body: values });
          await queryClient.invalidateQueries({ queryKey: ['weddings'] });
        })}
      >
        {!wedding.canAdminister && <Notice>Só os noivos e a pessoa responsável podem alterar estes dados.</Notice>}
        <FormError message={errors.root?.message} />
        {isSubmitSuccessful && !errors.root && <Notice tone="success">Dados salvos.</Notice>}
        <WeddingFields register={form.register} errors={errors} />
        {wedding.canAdminister && <div className="actions"><Button type="submit" busy={isSubmitting}>Salvar dados</Button></div>}
      </form>
      {wedding.owner && <DeleteWedding wedding={wedding} />}
    </section>
  );
}

function DeleteWedding({ wedding }: { wedding: Wedding }) {
  const [confirming, setConfirming] = useState(false);
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const remove = useMutation({
    mutationFn: () => api(`/weddings/${wedding.id}`, { method: 'DELETE' }),
    onSuccess: async () => {
      await navigate('/app');
      queryClient.removeQueries({ queryKey: ['weddings'] });
    },
  });
  return (
    <div className="section">
      <h2>Excluir casamento</h2>
      <p>Apaga convidados, respostas e programação para toda a equipe.</p>
      <div className="actions"><Button variant="danger" onClick={() => setConfirming(true)}>Excluir casamento</Button></div>
      {confirming && (
        <ConfirmDialog title={`Excluir ${wedding.title}?`} confirmLabel="Excluir casamento" busy={remove.isPending}
          error={remove.error?.message} onConfirm={() => remove.mutate()} onClose={() => setConfirming(false)}>
          <p>Todos os convites param de funcionar na hora. Não dá para desfazer.</p>
        </ConfirmDialog>
      )}
    </div>
  );
}
