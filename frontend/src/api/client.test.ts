import { beforeEach, expect, it, vi } from 'vitest';
import { api, ApiError, setAccessToken, setSessionLostHandler } from './client';

const json = (status: number, body: unknown) => new Response(JSON.stringify(body), { status });
const expired = () => json(401, { code: 'INVALID_SESSION', detail: 'Sua sessão expirou.' });

const fetchMock = vi.fn<typeof fetch>();

beforeEach(() => {
  fetchMock.mockReset();
  vi.stubGlobal('fetch', fetchMock);
  setAccessToken('antigo');
});

it('renova uma única vez quando várias requisições expiram juntas', async () => {
  fetchMock.mockImplementation(async (url, init) => {
    if (String(url).endsWith('/auth/refresh')) return json(200, { accessToken: 'novo', user: {} });
    const { Authorization } = init?.headers as Record<string, string>;
    return Authorization === 'Bearer novo' ? json(200, { ok: true }) : expired();
  });

  await expect(Promise.all([api('/a'), api('/b'), api('/c')])).resolves.toHaveLength(3);

  expect(fetchMock.mock.calls.filter(([url]) => String(url).endsWith('/auth/refresh'))).toHaveLength(1);
});

it('avisa quando a sessão não pode ser renovada', async () => {
  const sessionLost = vi.fn();
  setSessionLostHandler(sessionLost);
  fetchMock.mockImplementation(async () => expired());

  await expect(api('/a')).rejects.toBeInstanceOf(ApiError);

  expect(sessionLost).toHaveBeenCalledOnce();
});

it('entrega os erros por campo', async () => {
  fetchMock.mockResolvedValue(json(400, { code: 'VALIDATION_FAILED', detail: 'Revise', errors: { name: 'Informe o nome' } }));

  await expect(api('/a')).rejects.toMatchObject({ code: 'VALIDATION_FAILED', fieldErrors: { name: 'Informe o nome' } });
});
