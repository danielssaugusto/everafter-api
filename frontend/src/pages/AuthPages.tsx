import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation } from '@tanstack/react-query';
import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { Link, Navigate, useLocation } from 'react-router';
import { api } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import { AuthLayout } from '../components/layouts';
import { Button, FormError, Notice, TextField } from '../components/ui';
import { submitTo, tokenFromUrl } from '../lib/forms';
import { emailSchema, loginSchema, newPasswordSchema, registerSchema } from '../lib/validation';

const PASSWORD_HINT = 'Pelo menos 12 caracteres. Uma frase curta funciona bem.';

export function LoginPage() {
  const { user, login } = useAuth();
  const location = useLocation();
  const form = useForm({ resolver: zodResolver(loginSchema), defaultValues: { email: '', password: '' } });
  const { errors, isSubmitting } = form.formState;
  // O destino vem do estado interno do roteador, nunca da URL: não há redirecionamento para outro site.
  const destination = (location.state as { from?: string } | null)?.from ?? '/app';

  if (user) return <Navigate to={destination} replace />;

  return (
    <AuthLayout title="Entrar" footer={<>Ainda não tem conta? <Link to="/criar-conta">Criar conta</Link></>}>
      <form className="stack" noValidate onSubmit={submitTo(form, ({ email, password }) => login(email, password))}>
        <FormError message={errors.root?.message} />
        {errors.root?.type === 'EMAIL_NOT_VERIFIED' && <ResendVerification email={form.getValues('email')} />}
        <TextField label="E-mail" type="email" autoComplete="email" error={errors.email?.message} {...form.register('email')} />
        <TextField label="Senha" type="password" autoComplete="current-password" error={errors.password?.message} {...form.register('password')} />
        <Button type="submit" busy={isSubmitting}>Entrar</Button>
        <p><Link to="/esqueci-senha">Esqueci minha senha</Link></p>
      </form>
    </AuthLayout>
  );
}

function ResendVerification({ email }: { email: string }) {
  const resend = useMutation({
    mutationFn: () => api('/auth/verification-email', { method: 'POST', body: { email } }),
  });
  if (resend.isSuccess) return <Notice tone="success">Enviamos um novo link. Confira sua caixa de entrada.</Notice>;
  return (
    <>
      <FormError message={resend.error?.message} />
      <Button variant="secondary" busy={resend.isPending} onClick={() => resend.mutate()}>Reenviar e-mail de confirmação</Button>
    </>
  );
}

export function RegisterPage() {
  const [sentTo, setSentTo] = useState<string | null>(null);
  const form = useForm({
    resolver: zodResolver(registerSchema),
    defaultValues: { name: '', email: '', phone: '', password: '' },
  });
  const { errors, isSubmitting } = form.formState;

  if (sentTo) {
    return (
      <AuthLayout title="Confira seu e-mail" footer={<>Já confirmou? <Link to="/entrar">Entrar</Link></>}>
        <p>Enviamos uma mensagem para <strong>{sentTo}</strong>. Abra o link para confirmar sua conta.</p>
        <p>Não chegou? Veja no spam ou espere alguns minutos.</p>
      </AuthLayout>
    );
  }

  return (
    <AuthLayout title="Criar conta" footer={<>Já tem conta? <Link to="/entrar">Entrar</Link></>}>
      <form
        className="stack"
        noValidate
        onSubmit={submitTo(form, async (values) => {
          await api('/auth/register', { method: 'POST', body: values });
          setSentTo(values.email);
        })}
      >
        <FormError message={errors.root?.message} />
        <TextField label="Nome" autoComplete="name" error={errors.name?.message} {...form.register('name')} />
        <TextField label="E-mail" type="email" autoComplete="email" error={errors.email?.message} {...form.register('email')} />
        <TextField label="Telefone (opcional)" type="tel" autoComplete="tel-national" error={errors.phone?.message} {...form.register('phone')} />
        <TextField label="Senha" type="password" autoComplete="new-password" hint={PASSWORD_HINT} error={errors.password?.message} {...form.register('password')} />
        <Button type="submit" busy={isSubmitting}>Criar conta</Button>
      </form>
    </AuthLayout>
  );
}

/** Pede um clique em vez de confirmar sozinho: antivírus de e-mail abrem links e gastariam o token. */
export function VerifyEmailPage() {
  const [token] = useState(tokenFromUrl);
  const verify = useMutation({
    mutationFn: () => api('/auth/verify-email', { method: 'POST', body: { token } }),
  });

  if (verify.isSuccess) {
    return (
      <AuthLayout title="E-mail confirmado">
        <p>Sua conta está pronta.</p>
        <Link to="/entrar" className="button primary">Entrar</Link>
      </AuthLayout>
    );
  }
  return (
    <AuthLayout title="Confirmar e-mail" footer={<Link to="/entrar">Voltar para entrar</Link>}>
      <FormError message={token ? verify.error?.message : 'Este link está incompleto. Abra-o de novo pelo e-mail.'} />
      <Button busy={verify.isPending} disabled={!token} onClick={() => verify.mutate()}>Confirmar meu e-mail</Button>
    </AuthLayout>
  );
}

export function ForgotPasswordPage() {
  const [sent, setSent] = useState(false);
  const form = useForm({ resolver: zodResolver(emailSchema), defaultValues: { email: '' } });
  const { errors, isSubmitting } = form.formState;

  return (
    <AuthLayout title="Recuperar acesso" footer={<Link to="/entrar">Voltar para entrar</Link>}>
      {sent ? (
        <Notice tone="success">Se houver uma conta com este e-mail, o link para criar uma nova senha chega em instantes.</Notice>
      ) : (
        <form
          className="stack"
          noValidate
          onSubmit={submitTo(form, async (values) => {
            await api('/auth/password-reset/request', { method: 'POST', body: values });
            setSent(true);
          })}
        >
          <FormError message={errors.root?.message} />
          <TextField label="E-mail da conta" type="email" autoComplete="email" error={errors.email?.message} {...form.register('email')} />
          <Button type="submit" busy={isSubmitting}>Enviar link</Button>
        </form>
      )}
    </AuthLayout>
  );
}

export function ResetPasswordPage() {
  const [token] = useState(tokenFromUrl);
  const [done, setDone] = useState(false);
  const form = useForm({ resolver: zodResolver(newPasswordSchema), defaultValues: { newPassword: '', confirmation: '' } });
  const { errors, isSubmitting } = form.formState;

  if (done) {
    return (
      <AuthLayout title="Senha alterada">
        <p>Encerramos as sessões abertas em outros aparelhos.</p>
        <Link to="/entrar" className="button primary">Entrar</Link>
      </AuthLayout>
    );
  }
  return (
    <AuthLayout title="Criar nova senha" footer={<Link to="/esqueci-senha">Pedir outro link</Link>}>
      <form
        className="stack"
        noValidate
        onSubmit={submitTo(form, async ({ newPassword }) => {
          await api('/auth/password-reset/confirm', { method: 'POST', body: { token, newPassword } });
          setDone(true);
        })}
      >
        <FormError message={errors.root?.message} />
        <TextField label="Nova senha" type="password" autoComplete="new-password" hint={PASSWORD_HINT} error={errors.newPassword?.message} {...form.register('newPassword')} />
        <TextField label="Repita a nova senha" type="password" autoComplete="new-password" error={errors.confirmation?.message} {...form.register('confirmation')} />
        <Button type="submit" busy={isSubmitting}>Salvar nova senha</Button>
      </form>
    </AuthLayout>
  );
}
