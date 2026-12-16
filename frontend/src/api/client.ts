import type { Session } from './types';

const BASE_PATH = '/api/v1';
const CSRF_HEADER = { 'X-Requested-With': 'EverAfter' };

export class ApiError extends Error {
  readonly status: number;
  readonly code: string;
  readonly fieldErrors: Record<string, string>;

  constructor(status: number, code: string, message: string, fieldErrors: Record<string, string> = {}) {
    super(message);
    this.status = status;
    this.code = code;
    this.fieldErrors = fieldErrors;
  }
}

/**
 * O token de acesso fica só na memória desta aba: um script injetado não encontra nada em localStorage,
 * e fechar a aba o descarta. A sessão sobrevive pelo cookie HttpOnly, que o JavaScript não lê.
 */
let accessToken: string | null = null;
let pendingRefresh: Promise<Session | null> | null = null;
let onSessionLost: () => void = () => {};

export function setAccessToken(token: string | null): void {
  accessToken = token;
}

export function setSessionLostHandler(handler: () => void): void {
  onSessionLost = handler;
}

interface RequestOptions {
  method?: 'GET' | 'POST' | 'PUT' | 'DELETE';
  body?: unknown;
  headers?: Record<string, string>;
}

export async function api<T = void>(path: string, options: RequestOptions = {}): Promise<T> {
  const response = await sendWithRefresh(path, options);
  const text = await response.text();
  return (text ? JSON.parse(text) : undefined) as T;
}

export async function apiBlob(path: string): Promise<Blob> {
  return (await sendWithRefresh(path, {})).blob();
}

/** Renova a sessão uma única vez por vez, mesmo com várias abas ou requisições simultâneas. */
export function refreshSession(): Promise<Session | null> {
  pendingRefresh ??= runExclusively(requestRefresh).finally(() => {
    pendingRefresh = null;
  });
  return pendingRefresh;
}

async function sendWithRefresh(path: string, options: RequestOptions): Promise<Response> {
  const usedToken = accessToken;
  const response = await send(path, options);
  if (response.ok) return response;
  if (response.status !== 401 || usedToken === null) throw await toApiError(response);

  // Outra requisição pode já ter renovado enquanto esta esperava.
  const renewed = accessToken !== usedToken && accessToken !== null ? true : (await refreshSession()) !== null;
  if (!renewed) {
    onSessionLost();
    throw await toApiError(response);
  }
  const retried = await send(path, options);
  if (!retried.ok) throw await toApiError(retried);
  return retried;
}

async function send(path: string, { method = 'GET', body, headers }: RequestOptions): Promise<Response> {
  try {
    return await fetch(BASE_PATH + path, {
      method,
      credentials: 'same-origin',
      headers: {
        Accept: 'application/json',
        ...(body !== undefined && { 'Content-Type': 'application/json' }),
        ...(accessToken && { Authorization: `Bearer ${accessToken}` }),
        ...headers,
      },
      body: body === undefined ? undefined : JSON.stringify(body),
    });
  } catch {
    throw new ApiError(0, 'NETWORK', 'Não foi possível falar com o servidor. Verifique sua conexão.');
  }
}

async function requestRefresh(): Promise<Session | null> {
  const response = await fetch(`${BASE_PATH}/auth/refresh`, {
    method: 'POST',
    credentials: 'same-origin',
    headers: CSRF_HEADER,
  }).catch(() => null);
  if (!response?.ok) {
    accessToken = null;
    return null;
  }
  const session = (await response.json()) as Session;
  accessToken = session.accessToken;
  return session;
}

function runExclusively<T>(task: () => Promise<T>): Promise<T> {
  return navigator.locks ? navigator.locks.request('everafter-refresh', task) : task();
}

async function toApiError(response: Response): Promise<ApiError> {
  const problem = await response
    .clone()
    .json()
    .catch(() => ({}));
  return new ApiError(
    response.status,
    problem.code ?? 'UNKNOWN',
    problem.code ? problem.detail : 'O servidor não respondeu como esperado. Tente novamente em instantes.',
    problem.errors,
  );
}

export function logoutRequest(): Promise<void> {
  return api('/auth/logout', { method: 'POST', headers: CSRF_HEADER });
}
