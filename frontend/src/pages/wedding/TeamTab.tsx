import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { useNavigate } from 'react-router';
import { api } from '../../api/client';
import type { Team } from '../../api/types';
import { Button, ConfirmDialog, FormError, Loading, Notice, QueryError, SelectField, TextField } from '../../components/ui';
import { formatDateTime, ROLE_LABELS } from '../../lib/format';
import { submitTo } from '../../lib/forms';
import { teamInviteSchema } from '../../lib/validation';
import { useWedding } from './WeddingPage';

type Member = Team['members'][number];

export default function TeamTab() {
  const wedding = useWedding();
  const queryClient = useQueryClient();
  const navigate = useNavigate();
  const [removing, setRemoving] = useState<Member | null>(null);
  const queryKey = ['weddings', wedding.id, 'team'];
  const basePath = `/weddings/${wedding.id}/team`;
  const team = useQuery({ queryKey, queryFn: () => api<Team>(basePath) });
  const refresh = () => queryClient.invalidateQueries({ queryKey });

  const cancelInvitation = useMutation({
    mutationFn: (id: string) => api(`${basePath}/invitations/${id}`, { method: 'DELETE' }),
    onSuccess: refresh,
  });
  const removeMember = useMutation({
    mutationFn: (member: Member) => api(`${basePath}/${member.id}`, { method: 'DELETE' }),
    onSuccess: async (_, member) => {
      setRemoving(null);
      if (!member.me) return refresh();
      await navigate('/app');
      queryClient.removeQueries({ queryKey: ['weddings'] });
    },
  });

  if (team.isPending) return <Loading />;
  if (team.isError) return <QueryError error={team.error} retry={() => void team.refetch()} />;

  return (
    <section aria-label="Equipe">
      <ul className="rows">
        {team.data.members.map((member) => (
          <li key={member.id} className="member">
            <div>
              <h2>{member.name}{member.me && ' (você)'}</h2>
              <p>{member.email}</p>
            </div>
            <span>{ROLE_LABELS[member.role]}{member.owner && ', responsável'}</span>
            {!member.owner && (wedding.canAdminister || member.me) && (
              <Button variant="quiet" onClick={() => setRemoving(member)}>{member.me ? 'Sair da equipe' : 'Remover'}</Button>
            )}
          </li>
        ))}
        {team.data.pendingInvitations.map((invitation) => (
          <li key={invitation.id} className="member">
            <div>
              <h2>{invitation.email}</h2>
              <p>Convite pendente até {formatDateTime(invitation.expiresAt)}</p>
            </div>
            <span>{ROLE_LABELS[invitation.role]}</span>
            {wedding.canAdminister && (
              <Button variant="quiet" busy={cancelInvitation.isPending} onClick={() => cancelInvitation.mutate(invitation.id)}>Cancelar convite</Button>
            )}
          </li>
        ))}
      </ul>
      <FormError message={cancelInvitation.error?.message} />
      {wedding.canAdminister && <InviteMemberForm path={`${basePath}/invitations`} onInvited={refresh} />}
      {removing && (
        <ConfirmDialog title={removing.me ? 'Sair da equipe?' : `Remover ${removing.name}?`}
          confirmLabel={removing.me ? 'Sair da equipe' : 'Remover da equipe'} busy={removeMember.isPending}
          error={removeMember.error?.message} onConfirm={() => removeMember.mutate(removing)} onClose={() => setRemoving(null)}>
          <p>O acesso a este casamento termina na hora. Para voltar, será preciso um novo convite.</p>
        </ConfirmDialog>
      )}
    </section>
  );
}

function InviteMemberForm({ path, onInvited }: { path: string; onInvited(): Promise<void> }) {
  const [sentTo, setSentTo] = useState<string | null>(null);
  const form = useForm({ resolver: zodResolver(teamInviteSchema), defaultValues: { email: '', role: 'ORGANIZER' as const } });
  const { errors, isSubmitting } = form.formState;
  return (
    <div className="section narrow">
      <h2>Convidar para a equipe</h2>
      <p>Noivos administram tudo. A organização cuida de convidados, convites e programação.</p>
      <form
        className="stack"
        noValidate
        onSubmit={submitTo(form, async (values) => {
          setSentTo(null);
          await api(path, { method: 'POST', body: values });
          setSentTo(values.email);
          form.reset();
          await onInvited();
        })}
      >
        <FormError message={errors.root?.message} />
        {sentTo && <Notice tone="success">Convite enviado para {sentTo}.</Notice>}
        <div className="field-row">
          <TextField label="E-mail" type="email" autoComplete="off" error={errors.email?.message} {...form.register('email')} />
          <SelectField label="Papel" error={errors.role?.message} {...form.register('role')}>
            {Object.entries(ROLE_LABELS).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
          </SelectField>
        </div>
        <div className="actions"><Button type="submit" busy={isSubmitting}>Enviar convite</Button></div>
      </form>
    </div>
  );
}
