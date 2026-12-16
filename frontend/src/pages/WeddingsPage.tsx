import { zodResolver } from '@hookform/resolvers/zod';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { Link, useNavigate } from 'react-router';
import { api } from '../api/client';
import type { Wedding, WeddingRole } from '../api/types';
import { Button, Dialog, FormError, Loading, QueryError, SelectField } from '../components/ui';
import { WeddingFields } from '../components/WeddingFields';
import { countdown, formatDate, ROLE_LABELS } from '../lib/format';
import { submitTo } from '../lib/forms';
import { weddingSchema } from '../lib/validation';

export default function WeddingsPage() {
  const [creating, setCreating] = useState(false);
  const weddings = useQuery({ queryKey: ['weddings'], queryFn: () => api<Wedding[]>('/weddings') });

  return (
    <>
      <header className="page-header">
        <h1>Casamentos</h1>
        <Button onClick={() => setCreating(true)}>Novo casamento</Button>
      </header>
      {weddings.isPending && <Loading />}
      {weddings.isError && <QueryError error={weddings.error} retry={() => void weddings.refetch()} />}
      {weddings.data?.length === 0 && (
        <p className="empty">Nenhum casamento por aqui. Crie o primeiro para começar a lista de convidados.</p>
      )}
      <ul className="rows">
        {weddings.data?.map((wedding) => (
          <li key={wedding.id} className="wedding-row">
            <div>
              <h2><Link to={`/app/casamentos/${wedding.id}`}>{wedding.title}</Link></h2>
              <p>{formatDate(wedding.eventDate)}, {wedding.venue}</p>
            </div>
            <div className="wedding-row-side">
              <strong>{countdown(wedding.eventDate)}</strong>
              <span>{ROLE_LABELS[wedding.myRole]}</span>
            </div>
          </li>
        ))}
      </ul>
      {creating && <CreateWeddingDialog onClose={() => setCreating(false)} />}
    </>
  );
}

function CreateWeddingDialog({ onClose }: { onClose(): void }) {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [role, setRole] = useState<WeddingRole>('BRIDE');
  const form = useForm({
    resolver: zodResolver(weddingSchema),
    defaultValues: { title: '', eventDate: '', eventTime: '', venue: '', address: '', welcomeText: '', rsvpDeadline: '' },
  });
  const { errors, isSubmitting } = form.formState;

  return (
    <Dialog title="Novo casamento" onClose={onClose}>
      <form
        className="stack"
        noValidate
        onSubmit={submitTo(form, async (values) => {
          const wedding = await api<Wedding>('/weddings', { method: 'POST', body: { ...values, role } });
          await queryClient.invalidateQueries({ queryKey: ['weddings'] });
          navigate(`/app/casamentos/${wedding.id}`);
        })}
      >
        <FormError message={errors.root?.message} />
        <SelectField label="Você é" value={role} onChange={(event) => setRole(event.target.value as WeddingRole)}>
          <option value="BRIDE">Noiva</option>
          <option value="GROOM">Noivo</option>
          <option value="ORGANIZER">Organização ou cerimonial</option>
        </SelectField>
        <WeddingFields register={form.register} errors={errors} />
        <div className="actions"><Button type="submit" busy={isSubmitting}>Criar casamento</Button></div>
      </form>
    </Dialog>
  );
}
