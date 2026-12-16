import { useQuery } from '@tanstack/react-query';
import type { ReactNode } from 'react';
import { Link, Navigate, NavLink, Outlet, useLocation } from 'react-router';
import { api } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import { Bloom } from './Bloom';
import { Button, Loading } from './ui';

export function Brand({ to = '/' }: { to?: string }) {
  return (
    <Link to={to} className="brand">
      EverAfter
    </Link>
  );
}

/** Só deixa passar quem tem sessão e guarda o destino para voltar a ele depois de entrar. */
export function RequireAuth() {
  const { user } = useAuth();
  const location = useLocation();
  if (user === undefined) return <Loading />;
  if (user === null) {
    return <Navigate to="/entrar" replace state={{ from: location.pathname + location.hash }} />;
  }
  return <Outlet />;
}

export function AppLayout() {
  const { user, logout } = useAuth();
  const unread = useQuery({
    queryKey: ['notifications', 'unread'],
    queryFn: () => api<{ unread: number }>('/notifications/unread-count'),
    refetchInterval: 60_000,
  });
  const unreadCount = unread.data?.unread ?? 0;

  return (
    <>
      <a href="#conteudo" className="skip-link">
        Ir para o conteúdo
      </a>
      <header className="topbar">
        <Brand to="/app" />
        <nav aria-label="Principal">
          <NavLink to="/app" end>
            Casamentos
          </NavLink>
          <NavLink to="/app/avisos">
            Avisos
            {unreadCount > 0 && <span className="count"> {unreadCount > 99 ? '99+' : unreadCount}</span>}
          </NavLink>
          <NavLink to="/app/conta">{user?.name.split(' ')[0]}</NavLink>
          <Button variant="quiet" onClick={() => void logout()}>
            Sair
          </Button>
        </nav>
      </header>
      <main id="conteudo" className="page">
        <Outlet />
      </main>
    </>
  );
}

export function AuthLayout({ title, children, footer }: { title: string; children: ReactNode; footer?: ReactNode }) {
  return (
    <div className="auth">
      <main className="auth-panel">
        <Brand />
        <h1>{title}</h1>
        {children}
        {footer && <p className="auth-footer">{footer}</p>}
      </main>
      <div className="auth-art" aria-hidden="true">
        <Bloom confirmed={150} pending={60} />
      </div>
    </div>
  );
}
