import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation } from '@tanstack/react-query';
import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { api } from '../api/client';
import type { User } from '../api/types';
import { useAuth } from '../auth/AuthContext';
import { Button, Dialog, FormError, Notice, TextField } from '../components/ui';
import { downloadBlob } from '../lib/download';
import { formatPhone } from '../lib/format';
import { submitTo } from '../lib/forms';
import { changePasswordSchema, passwordSchema, profileSchema } from '../lib/validation';

export default function AccountPage() {
  return (
    <div className="narrow">
      <header className="page-header"><h1>Sua conta</h1></header>
      <ProfileSection />
      <PasswordSection />
      <PrivacySection />
    </div>
  );
}

function ProfileSection() {
  const { user, updateUser } = useAuth();
  const form = useForm({
    resolver: zodResolver(profileSchema),
    defaultValues: { name: user?.name ?? '', phone: formatPhone(user?.phone ?? null) },
  });
  const { errors, isSubmitting, isSubmitSuccessful } = form.formState;
  return (
    <section className="section">
      <h2>Perfil</h2>
      <form
        className="stack"
        noValidate
        onSubmit={submitTo(form, async (values) => updateUser(await api<User>('/me', { method: 'PUT', body: values })))}
      >
        <FormError message={errors.root?.message} />
        {isSubmitSuccessful && !errors.root && <Notice tone="success">Perfil salvo.</Notice>}
        <TextField label="Nome" autoComplete="name" error={errors.name?.message} {...form.register('name')} />
        <TextField label="E-mail" value={user?.email ?? ''} readOnly hint="O e-mail identifica sua conta e não pode ser alterado." />
        <TextField label="Telefone (opcional)" type="tel" autoComplete="tel-national" error={errors.phone?.message} {...form.register('phone')} />
        <div className="actions"><Button type="submit" busy={isSubmitting}>Salvar perfil</Button></div>
      </form>
    </section>
  );
}

function PasswordSection() {
  const { forget } = useAuth();
  const form = useForm({
    resolver: zodResolver(changePasswordSchema),
    defaultValues: { currentPassword: '', newPassword: '', confirmation: '' },
  });
  const { errors, isSubmitting } = form.formState;
  return (
    <section className="section">
      <h2>Senha</h2>
      <p>Ao trocar a senha, você sai de todos os aparelhos e entra de novo com a nova.</p>
      <form
        className="stack"
        noValidate
        onSubmit={submitTo(form, async ({ currentPassword, newPassword }) => {
          await api('/me/password', { method: 'PUT', body: { currentPassword, newPassword } });
          forget();
        })}
      >
        <FormError message={errors.root?.message} />
        <TextField label="Senha atual" type="password" autoComplete="current-password" error={errors.currentPassword?.message} {...form.register('currentPassword')} />
        <TextField label="Nova senha" type="password" autoComplete="new-password" error={errors.newPassword?.message} {...form.register('newPassword')} />
        <TextField label="Repita a nova senha" type="password" autoComplete="new-password" error={errors.confirmation?.message} {...form.register('confirmation')} />
        <div className="actions"><Button type="submit" busy={isSubmitting}>Trocar senha</Button></div>
      </form>
    </section>
  );
}

function PrivacySection() {
  const [deleting, setDeleting] = useState(false);
  const exportData = useMutation({
    mutationFn: () => api('/me/export'),
    onSuccess: (data) =>
      downloadBlob(new Blob([JSON.stringify(data, null, 2)], { type: 'application/json' }), 'meus-dados-everafter.json'),
  });
  return (
    <section className="section">
      <h2>Seus dados</h2>
      <p>Você pode baixar uma cópia dos dados da sua conta ou excluí-la quando quiser.</p>
      <FormError message={exportData.error?.message} />
      <div className="actions">
        <Button variant="secondary" busy={exportData.isPending} onClick={() => exportData.mutate()}>Baixar meus dados</Button>
        <Button variant="danger" onClick={() => setDeleting(true)}>Excluir conta</Button>
      </div>
      {deleting && <DeleteAccountDialog onClose={() => setDeleting(false)} />}
    </section>
  );
}

function DeleteAccountDialog({ onClose }: { onClose(): void }) {
  const form = useForm({ resolver: zodResolver(passwordSchema), defaultValues: { password: '' } });
  const { errors, isSubmitting } = form.formState;
  return (
    <Dialog title="Excluir sua conta?" onClose={onClose}>
      <form
        className="stack"
        noValidate
        onSubmit={submitTo(form, async (values) => {
          await api('/me/deletion', { method: 'POST', body: values });
          window.location.assign('/'); // recarregar descarta tudo o que estava em memória
        })}
      >
        <p>
          Casamentos que só você organiza serão apagados, com convidados e respostas. Os que têm mais gente na equipe
          continuam, com outra pessoa como responsável. Não dá para desfazer.
        </p>
        <FormError message={errors.root?.message} />
        <TextField label="Digite sua senha" type="password" autoComplete="current-password" error={errors.password?.message} {...form.register('password')} />
        <div className="actions">
          <Button type="submit" variant="danger" busy={isSubmitting}>Excluir conta</Button>
          <Button variant="secondary" onClick={onClose}>Voltar</Button>
        </div>
      </form>
    </Dialog>
  );
}
