export type WeddingRole = 'GROOM' | 'BRIDE' | 'ORGANIZER';
export type AgeGroup = 'ADULT' | 'CHILD' | 'BABY';
export type RsvpStatus = 'PENDING' | 'CONFIRMED' | 'REJECTED';
export type InviteStatus = 'PENDING' | 'SENT' | 'ANSWERED' | 'CANCELLED';

export interface User {
  id: string;
  name: string;
  email: string;
  phone: string | null;
}

export interface Session {
  accessToken: string;
  expiresInSeconds: number;
  user: User;
}

export interface Page<T> {
  items: T[];
  page: number;
  totalPages: number;
  totalItems: number;
}

export interface Wedding {
  id: string;
  title: string;
  eventDate: string;
  eventTime: string;
  venue: string;
  address: string | null;
  welcomeText: string | null;
  rsvpDeadline: string;
  myRole: WeddingRole;
  owner: boolean;
  canAdminister: boolean;
}

export interface Summary {
  families: number;
  guests: number;
  confirmed: number;
  rejected: number;
  pending: number;
  confirmedAdults: number;
  confirmedChildren: number;
  confirmedBabies: number;
}

export interface Guest {
  id: string;
  name: string;
  ageGroup: AgeGroup;
  rsvpStatus: RsvpStatus;
  dietaryNotes: string | null;
  answeredAt: string | null;
}

export interface Invite {
  status: InviteStatus;
  link: string | null;
  sentAt: string | null;
  guestMessage: string | null;
}

export interface Family {
  id: string;
  name: string;
  contactEmail: string | null;
  contactPhone: string | null;
  guests: Guest[];
  invite: Invite;
}

export interface ScheduleItem {
  id: string;
  startsAt: string;
  title: string;
  description: string | null;
}

export interface Team {
  members: { id: string; name: string; email: string; role: WeddingRole; owner: boolean; me: boolean }[];
  pendingInvitations: { id: string; email: string; role: WeddingRole; expiresAt: string }[];
}

export interface Notification {
  id: string;
  weddingId: string | null;
  title: string;
  message: string;
  read: boolean;
  createdAt: string;
}

export interface PublicInvite {
  weddingTitle: string;
  eventDate: string;
  eventTime: string;
  venue: string;
  address: string | null;
  welcomeText: string | null;
  rsvpDeadline: string;
  rsvpOpen: boolean;
  familyName: string;
  guestMessage: string | null;
  guests: { id: string; name: string; ageGroup: AgeGroup; status: RsvpStatus; dietaryNotes: string | null }[];
  schedule: ScheduleItem[];
}
