import { zodResolver } from '@hookform/resolvers/zod';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { useForm } from 'react-hook-form';
import type { z } from 'zod';
import { api } from '../api/client';
import type { PublicInvite } from '../api/types';
import { Bloom } from '../components/Bloom';
import { Button, FormError, Loading, Notice, TextAreaField, TextField } from '../components/ui';
import { AGE_LABELS, formatDate, formatLongDate, formatTime, plural } from '../lib/format';
import { submitTo, tokenFromUrl } from '../lib/forms';
import { rsvpSchema } from '../lib/validation';

type RsvpInput = z.input<typeof rsvpSchema>;
type RsvpOutput = z.output<typeof rsvpSchema>;

export default function PublicInvitePage() {
  const [token] = useState(tokenFromUrl);
  const invite = useQuery({
    queryKey: ['public-invite'],
    queryFn: () => api<PublicInvite>('/public/invite', { headers: { 'X-Invite-Token': token } }),
    enabled: token !== '',
  });

  if (!token) return <InviteProblem message="Este link está incompleto. Abra-o de novo pela mensagem que você recebeu." />;
  if (invite.isPending) return <Loading />;
  if (invite.isError) return <InviteProblem message={invite.error.message} />;
  return <InviteContent token={token} invite={invite.data} />;
}

function InviteProblem({ message }: { message: string }) {
  return (
    <main className="page narrow stack">
      <h1>Não foi possível abrir o convite</h1>
      <p>{message}</p>
    </main>
  );
}

function InviteContent({ token, invite }: { token: string; invite: PublicInvite }) {
  const confirmed = invite.guests.filter((guest) => guest.status === 'CONFIRMED').length;
  const answered = invite.guests.every((guest) => guest.status !== 'PENDING');
  const [editing, setEditing] = useState(!answered);
  const mapsUrl = `https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(`${invite.venue} ${invite.address ?? ''}`)}`;

  return (
    <main className="invite">
      <header className="invite-cover">
        <Bloom confirmed={160} pending={40} className="invite-bloom" />
        <div className="invite-card">
          <p>{invite.familyName}, vocês estão convidados</p>
          <h1>{invite.weddingTitle}</h1>
          <p>{formatLongDate(invite.eventDate)}<br />às {formatTime(invite.eventTime)}</p>
          <p>
            {invite.venue}
            {invite.address && <><br />{invite.address}</>}
            <br />
            <a href={mapsUrl} target="_blank" rel="noopener noreferrer">Ver no mapa</a>
          </p>
        </div>
      </header>
      <div className="invite-body">
        {invite.welcomeText && <p className="welcome">{invite.welcomeText}</p>}
        {invite.schedule.length > 0 && (
          <section>
            <h2>Programação</h2>
            <ol className="schedule">
              {invite.schedule.map((item) => (
                <li key={item.id}>
                  <time>{formatTime(item.startsAt)}</time>
                  <div><h3>{item.title}</h3>{item.description && <p>{item.description}</p>}</div>
                </li>
              ))}
            </ol>
          </section>
        )}
        <section>
          <h2>Confirme a presença</h2>
          {!invite.rsvpOpen && <Notice>O prazo para responder terminou em {formatDate(invite.rsvpDeadline)}. Para mudar algo, fale com os noivos.</Notice>}
          {answered && !editing && (
            <Notice tone="success">
              {confirmed > 0 ? `Resposta registrada: ${plural(confirmed, 'pessoa vai', 'pessoas vão')}.` : 'Resposta registrada. Sentiremos falta de vocês.'}
            </Notice>
          )}
          {invite.rsvpOpen && editing && <RsvpForm token={token} invite={invite} onSaved={() => setEditing(false)} />}
          {invite.rsvpOpen && !editing && (
            <div className="actions"><Button variant="secondary" onClick={() => setEditing(true)}>Mudar resposta</Button></div>
          )}
        </section>
      </div>
    </main>
  );
}

function RsvpForm({ token, invite, onSaved }: { token: string; invite: PublicInvite; onSaved(): void }) {
  const queryClient = useQueryClient();
  const form = useForm<RsvpInput, unknown, RsvpOutput>({
    resolver: zodResolver(rsvpSchema),
    defaultValues: {
      answers: invite.guests.map((guest) => ({
        guestId: guest.id,
        attending: guest.status === 'PENDING' ? undefined : guest.status === 'CONFIRMED' ? 'yes' : 'no',
        dietaryNotes: guest.dietaryNotes ?? '',
      })),
      message: invite.guestMessage ?? '',
    },
  });
  const { errors, isSubmitting } = form.formState;

  return (
    <form
      className="stack"
      noValidate
      onSubmit={submitTo(form, async ({ answers, message }) => {
        const updated = await api<PublicInvite>('/public/invite/rsvp', {
          method: 'PUT',
          headers: { 'X-Invite-Token': token },
          body: { answers: answers.map((answer) => ({ ...answer, attending: answer.attending === 'yes' })), message },
        });
        queryClient.setQueryData(['public-invite'], updated);
        onSaved();
      })}
    >
      <p>Responda até {formatDate(invite.rsvpDeadline)}.</p>
      {invite.guests.map((guest, index) => {
        const error = errors.answers?.[index]?.attending?.message;
        return (
          <fieldset key={guest.id} className="rsvp-guest" aria-describedby={error ? `error-${guest.id}` : undefined}>
            <legend>{guest.name}{guest.ageGroup !== 'ADULT' && ` (${AGE_LABELS[guest.ageGroup].toLowerCase()})`}</legend>
            <div className="choices">
              <label><input type="radio" value="yes" {...form.register(`answers.${index}.attending`)} /><span>Vai</span></label>
              <label><input type="radio" value="no" {...form.register(`answers.${index}.attending`)} /><span>Não vai</span></label>
            </div>
            {error && <p id={`error-${guest.id}`} className="field-error">{error}</p>}
            {form.watch(`answers.${index}.attending`) === 'yes' && (
              <TextField label="Restrição alimentar (opcional)" hint="Só a equipe do casamento vê esta informação." error={errors.answers?.[index]?.dietaryNotes?.message} {...form.register(`answers.${index}.dietaryNotes`)} />
            )}
          </fieldset>
        );
      })}
      <TextAreaField label="Recado para os noivos (opcional)" error={errors.message?.message} {...form.register('message')} />
      <FormError message={errors.root?.message} />
      <div className="actions"><Button type="submit" busy={isSubmitting}>Enviar resposta</Button></div>
    </form>
  );
}
