import { useQueryClient } from '@tanstack/react-query';
import { createContext, type ReactNode, use, useCallback, useEffect, useMemo, useState } from 'react';
import { api, logoutRequest, refreshSession, setAccessToken, setSessionLostHandler } from '../api/client';
import type { Session, User } from '../api/types';

interface Auth {
  /** `undefined` enquanto a sessão anterior está sendo recuperada. */
  user: User | null | undefined;
  login(email: string, password: string): Promise<void>;
  logout(): Promise<void>;
  updateUser(user: User): void;
  /** Descarta a sessão local depois que o servidor já a encerrou. */
  forget(): void;
}

const AuthContext = createContext<Auth | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient();
  const [user, setUser] = useState<User | null | undefined>(undefined);

  const forget = useCallback(() => {
    setAccessToken(null);
    queryClient.clear(); // nada de um usuário pode aparecer para o próximo
    setUser(null);
  }, [queryClient]);

  useEffect(() => {
    setSessionLostHandler(forget);
    refreshSession().then((session) => setUser(session?.user ?? null));
  }, [forget]);

  const auth = useMemo<Auth>(
    () => ({
      user,
      async login(email, password) {
        const session = await api<Session>('/auth/login', { method: 'POST', body: { email, password } });
        setAccessToken(session.accessToken);
        setUser(session.user);
      },
      async logout() {
        await logoutRequest();
        forget();
      },
      updateUser: setUser,
      forget,
    }),
    [user, forget],
  );

  return <AuthContext value={auth}>{children}</AuthContext>;
}

export function useAuth(): Auth {
  const auth = use(AuthContext);
  if (!auth) throw new Error('useAuth precisa estar dentro de AuthProvider');
  return auth;
}
