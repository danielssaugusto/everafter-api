import { describe, expect, it } from 'vitest';
import { familySchema, loginSchema, registerSchema, toInternationalPhone, weddingSchema } from './validation';

describe('telefone', () => {
  it.each([
    ['(11) 91234-5678', '+5511912345678'],
    ['11 3333-4444', '+551133334444'],
    ['+351 912 345 678', '+351912345678'],
    ['912345678', null],
    ['telefone', null],
  ])('%s vira %s', (input, expected) => expect(toInternationalPhone(input)).toBe(expected));
});

describe('cadastro', () => {
  const valid = { name: ' Ana ', email: 'ana@exemplo.com', phone: '', password: 'girassol-azul-42' };

  it('limpa os dados antes de enviar', () => {
    expect(registerSchema.parse(valid)).toMatchObject({ name: 'Ana', phone: null });
  });

  it.each(['curta', 'minhasenha2026', 'aaaaaaaaaaaaaa', 'xx123456789xx'])('recusa a senha %s', (password) => {
    expect(registerSchema.safeParse({ ...valid, password }).success).toBe(false);
  });

  it('recusa caracteres que invertem a direção do texto', () => {
    expect(registerSchema.safeParse({ ...valid, name: 'Ana‮exe' }).success).toBe(false);
  });
});

it('login não revela regras de senha', () => {
  expect(loginSchema.safeParse({ email: 'ana@exemplo.com', password: 'x' }).success).toBe(true);
});

it('prazo não pode passar da data do casamento', () => {
  const wedding = {
    title: 'A', eventDate: '2030-05-10', eventTime: '16:00', venue: 'B', address: '', welcomeText: 'Oi\nvocês',
    rsvpDeadline: '2030-05-11',
  };
  expect(weddingSchema.safeParse(wedding).error?.issues[0]?.path).toEqual(['rsvpDeadline']);
  expect(weddingSchema.safeParse({ ...wedding, rsvpDeadline: '2030-05-10' }).success).toBe(true);
});

it('família precisa de ao menos um convidado', () => {
  const family = { name: 'Souza', contactEmail: '', contactPhone: '', guests: [] };
  expect(familySchema.safeParse(family).success).toBe(false);
});
