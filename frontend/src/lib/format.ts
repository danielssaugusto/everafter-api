import type { AgeGroup, InviteStatus, RsvpStatus, WeddingRole } from '../api/types';

export const ROLE_LABELS: Record<WeddingRole, string> = { BRIDE: 'Noiva', GROOM: 'Noivo', ORGANIZER: 'Organização' };
export const AGE_LABELS: Record<AgeGroup, string> = { ADULT: 'Adulto', CHILD: 'Criança', BABY: 'Bebê' };
export const RSVP_LABELS: Record<RsvpStatus, string> = {
  PENDING: 'Sem resposta',
  CONFIRMED: 'Vai',
  REJECTED: 'Não vai',
};
export const INVITE_LABELS: Record<InviteStatus, string> = {
  PENDING: 'Ainda não enviado',
  SENT: 'Enviado, sem resposta',
  ANSWERED: 'Respondido',
  CANCELLED: 'Cancelado',
};

/** Datas sem horário são montadas no fuso local; `new Date('2027-05-01')` poderia cair no dia anterior. */
function parseDate(isoDate: string): Date {
  const [year = 0, month = 1, day = 1] = isoDate.split('-').map(Number);
  return new Date(year, month - 1, day);
}

export const formatDate = (isoDate: string): string =>
  parseDate(isoDate).toLocaleDateString('pt-BR', { day: 'numeric', month: 'long', year: 'numeric' });

export const formatLongDate = (isoDate: string): string =>
  parseDate(isoDate).toLocaleDateString('pt-BR', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' });

export const formatDateTime = (instant: string): string =>
  new Date(instant).toLocaleString('pt-BR', { dateStyle: 'short', timeStyle: 'short' });

export const formatTime = (time: string): string => time.slice(0, 5);

export function daysUntil(isoDate: string, today = new Date()): number {
  const start = new Date(today.getFullYear(), today.getMonth(), today.getDate());
  return Math.round((parseDate(isoDate).getTime() - start.getTime()) / 86_400_000);
}

export function countdown(isoDate: string): string {
  const days = daysUntil(isoDate);
  if (days === 0) return 'É hoje';
  if (days < 0) return 'Já aconteceu';
  return days === 1 ? 'Falta 1 dia' : `Faltam ${days} dias`;
}

export const plural = (count: number, one: string, many: string): string => `${count} ${count === 1 ? one : many}`;

export function formatPhone(phone: string | null): string {
  const brazilian = /^\+55(\d{2})(\d{4,5})(\d{4})$/.exec(phone ?? '');
  return brazilian ? `(${brazilian[1]}) ${brazilian[2]}-${brazilian[3]}` : (phone ?? '');
}
