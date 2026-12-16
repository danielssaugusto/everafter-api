import type { FieldErrors, UseFormRegister } from 'react-hook-form';
import type { z } from 'zod';
import type { weddingSchema } from '../lib/validation';
import { TextAreaField, TextField } from './ui';

export type WeddingInput = z.input<typeof weddingSchema>;

interface Props {
  register: UseFormRegister<WeddingInput>;
  errors: FieldErrors<WeddingInput>;
}

export function WeddingFields({ register, errors }: Props) {
  return (
    <>
      <TextField label="Nome do casamento" placeholder="Ana e Bruno" error={errors.title?.message} {...register('title')} />
      <div className="field-row">
        <TextField label="Data" type="date" error={errors.eventDate?.message} {...register('eventDate')} />
        <TextField label="Horário" type="time" error={errors.eventTime?.message} {...register('eventTime')} />
      </div>
      <TextField label="Local" error={errors.venue?.message} {...register('venue')} />
      <TextField label="Endereço (opcional)" error={errors.address?.message} {...register('address')} />
      <TextField
        label="Confirmar presença até"
        type="date"
        hint="Depois desta data os convidados não conseguem mais responder."
        error={errors.rsvpDeadline?.message}
        {...register('rsvpDeadline')}
      />
      <TextAreaField label="Mensagem no convite (opcional)" error={errors.welcomeText?.message} {...register('welcomeText')} />
    </>
  );
}
