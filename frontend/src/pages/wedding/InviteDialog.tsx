import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { api } from '../../api/client';
import type { Family, Invite, Wedding } from '../../api/types';
import { Button, Dialog, FormError, Notice, TextField } from '../../components/ui';
import { formatDate, INVITE_LABELS } from '../../lib/format';

type InviteAction = 'send-email' | 'mark-sent' | 'regenerate' | 'cancel';

const SUCCESS_MESSAGES: Record<InviteAction, string> = {
  'send-email': 'Convite enviado por e-mail.',
  'mark-sent': 'Convite marcado como enviado.',
  regenerate: 'Novo link gerado. O anterior não abre mais.',
  cancel: 'Convite cancelado. O link não abre mais.',
};

function whatsAppUrl(wedding: Wedding, family: Family, link: string): string {
  const message = `${family.name}, vocês estão convidados para ${wedding.title}! Vejam o convite e confirmem a presença até ${formatDate(wedding.rsvpDeadline)}: ${link}`;
  const number = family.contactPhone?.replace(/\D/g, '') ?? '';
  return `https://wa.me/${number}?text=${encodeURIComponent(message)}`;
}

export function InviteDialog({ wedding, family, onClose }: { wedding: Wedding; family: Family; onClose(): void }) {
  const queryClient = useQueryClient();
  const [invite, setInvite] = useState(family.invite);
  const [copied, setCopied] = useState(false);
  const action = useMutation({
    mutationFn: (name: InviteAction) =>
      api<Invite>(`/weddings/${wedding.id}/families/${family.id}/invite/${name}`, { method: 'POST' }),
    onSuccess: (updated) => {
      setInvite(updated);
      setCopied(false);
      return queryClient.invalidateQueries({ queryKey: ['weddings', wedding.id, 'families'] });
    },
  });
  const run = (name: InviteAction) => action.mutate(name);

  async function copyLink(link: string) {
    await navigator.clipboard.writeText(link);
    setCopied(true);
  }

  return (
    <Dialog title={`Convite de ${family.name}`} onClose={onClose}>
      <div className="stack">
        <p className={`invite-status ${invite.status.toLowerCase()}`}>{INVITE_LABELS[invite.status]}</p>
        <FormError message={action.error?.message} />
        {action.isSuccess && <Notice tone="success">{SUCCESS_MESSAGES[action.variables]}</Notice>}
        {invite.link ? (
          <>
            <TextField label="Link do convite" readOnly value={invite.link} onFocus={(event) => event.target.select()}
              hint="Quem tiver este link pode responder por esta família." />
            <div className="actions">
              <a className="button primary" href={whatsAppUrl(wedding, family, invite.link)} target="_blank" rel="noopener noreferrer" onClick={() => run('mark-sent')}>
                Enviar por WhatsApp
              </a>
              {family.contactEmail && (
                <Button variant="secondary" busy={action.isPending} onClick={() => run('send-email')}>Enviar por e-mail</Button>
              )}
              <Button variant="secondary" onClick={() => void copyLink(invite.link!)}>{copied ? 'Link copiado' : 'Copiar link'}</Button>
            </div>
            <div className="actions separated">
              <Button variant="quiet" busy={action.isPending} onClick={() => run('regenerate')}>Gerar novo link</Button>
              <Button variant="quiet" busy={action.isPending} onClick={() => run('cancel')}>Cancelar convite</Button>
            </div>
          </>
        ) : (
          <>
            <p>O link deste convite não abre mais. Gere um novo para convidar a família outra vez.</p>
            <div className="actions"><Button busy={action.isPending} onClick={() => run('regenerate')}>Gerar novo link</Button></div>
          </>
        )}
      </div>
    </Dialog>
  );
}
