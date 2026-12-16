import { z } from 'zod';

// Evita `new Function`, que a Content-Security-Policy bloqueia.
z.config({ jitless: true });

/*
 * Mesmas regras do backend. Aqui elas dão retorno imediato a quem preenche;
 * quem garante a segurança é a validação do servidor.
 */

const CONTROL_CHARACTERS = /[\p{Cc}‪-‮⁦-⁩]/u;
const EMAIL = /^[A-Za-z0-9._%+-]{1,64}@(?:[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?\.)+[A-Za-z]{2,63}$/;
const PREDICTABLE_PARTS = [
  '123456', '654321', 'abcdef', 'qwerty', 'asdfgh', 'password', 'senha', 'everafter', 'casamento',
];

const text = (max: number) => z.string().trim().max(max, `Use até ${max} caracteres`);

const singleLine = (max: number) =>
  text(max).refine((value) => !CONTROL_CHARACTERS.test(value), 'Use apenas texto simples');

const multiline = (max: number) =>
  text(max).refine((value) => !CONTROL_CHARACTERS.test(value.replace(/[\r\n]/g, '')), 'Use apenas texto simples');

const required = (max: number, message: string) => singleLine(max).refine((value) => value !== '', message);

const emptyToNull = (value: string) => (value === '' ? null : value);

const email = z
  .string()
  .trim()
  .min(1, 'Informe um e-mail')
  .max(254, 'O e-mail é longo demais')
  .regex(EMAIL, 'Informe um e-mail válido');

const optionalEmail = z.union([z.literal('').transform(() => null), email]);

/** Aceita "(11) 91234-5678" ou "+351 912 345 678" e devolve no padrão internacional. */
export function toInternationalPhone(input: string): string | null {
  const digits = input.replace(/\D/g, '');
  if (input.trim().startsWith('+')) return /^[1-9]\d{9,14}$/.test(digits) ? `+${digits}` : null;
  return /^[1-9]\d{9,10}$/.test(digits) ? `+55${digits}` : null;
}

const optionalPhone = z
  .string()
  .trim()
  .refine(
    (value) => value === '' || toInternationalPhone(value) !== null,
    'Informe um telefone com DDD, por exemplo (11) 91234-5678',
  )
  .transform((value) => (value === '' ? null : toInternationalPhone(value)));

const strongPassword = z.string().refine((password) => {
  const lowerCase = password.toLowerCase();
  return (
    password.length >= 12 &&
    password.length <= 128 &&
    new Set(lowerCase).size >= 6 &&
    !PREDICTABLE_PARTS.some((part) => lowerCase.includes(part))
  );
}, 'Use de 12 a 128 caracteres e evite senhas comuns, sequências e repetições');

const currentPassword = z.string().min(1, 'Informe sua senha').max(128, 'Senha longa demais');

const confirmed = <T extends { newPassword: string; confirmation: string }>(schema: z.ZodType<T, T>) =>
  schema.refine((data) => data.newPassword === data.confirmation, {
    path: ['confirmation'],
    message: 'As senhas não são iguais',
  });

export const loginSchema = z.object({ email, password: currentPassword });

export const registerSchema = z.object({
  name: required(100, 'Informe seu nome'),
  email,
  phone: optionalPhone,
  password: strongPassword,
});

export const emailSchema = z.object({ email });

export const newPasswordSchema = confirmed(z.object({ newPassword: strongPassword, confirmation: z.string() }));

export const changePasswordSchema = confirmed(
  z.object({ currentPassword, newPassword: strongPassword, confirmation: z.string() }),
);

export const passwordSchema = z.object({ password: currentPassword });

export const profileSchema = z.object({ name: required(100, 'Informe seu nome'), phone: optionalPhone });

export const weddingSchema = z
  .object({
    title: required(120, 'Dê um nome ao casamento'),
    eventDate: z.string().min(1, 'Informe a data'),
    eventTime: z.string().min(1, 'Informe o horário'),
    venue: required(150, 'Informe o local'),
    address: singleLine(250).transform(emptyToNull),
    welcomeText: multiline(1000).transform(emptyToNull),
    rsvpDeadline: z.string().min(1, 'Informe o prazo de confirmação'),
  })
  .refine((wedding) => wedding.rsvpDeadline <= wedding.eventDate, {
    path: ['rsvpDeadline'],
    message: 'O prazo precisa ser até a data do casamento',
  });

export const familySchema = z.object({
  name: required(100, 'Dê um nome à família'),
  contactEmail: optionalEmail,
  contactPhone: optionalPhone,
  guests: z
    .array(
      z.object({
        id: z.string().nullable(),
        name: required(100, 'Informe o nome'),
        ageGroup: z.enum(['ADULT', 'CHILD', 'BABY']),
      }),
    )
    .min(1, 'Inclua ao menos um convidado')
    .max(20, 'Cada família pode ter até 20 convidados'),
});

export const scheduleSchema = z.object({
  startsAt: z.string().min(1, 'Informe o horário'),
  title: required(100, 'Informe o que vai acontecer'),
  description: singleLine(300).transform(emptyToNull),
});

export const teamInviteSchema = z.object({ email, role: z.enum(['GROOM', 'BRIDE', 'ORGANIZER']) });

export const rsvpSchema = z.object({
  answers: z.array(
    z.object({
      guestId: z.string(),
      attending: z.enum(['yes', 'no'], 'Diga se esta pessoa vai'),
      dietaryNotes: singleLine(300).transform(emptyToNull),
    }),
  ),
  message: multiline(500).transform(emptyToNull),
});
