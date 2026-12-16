import { zodResolver } from '@hookform/resolvers/zod';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { useFieldArray, useForm } from 'react-hook-form';
import type { z } from 'zod';
import { api } from '../../api/client';
import type { Family } from '../../api/types';
import { Button, ConfirmDialog, Dialog, FormError, SelectField, TextField } from '../../components/ui';
import { AGE_LABELS, formatPhone } from '../../lib/format';
import { submitTo } from '../../lib/forms';
import { familySchema } from '../../lib/validation';

type FamilyInput = z.input<typeof familySchema>;

const MAX_GUESTS = 20;
const NEW_GUEST: FamilyInput['guests'][number] = { id: null, name: '', ageGroup: 'ADULT' };

function toInput(family?: Family): FamilyInput {
  return {
    name: family?.name ?? '',
    contactEmail: family?.contactEmail ?? '',
    contactPhone: formatPhone(family?.contactPhone ?? null),
    guests: family?.guests.map(({ id, name, ageGroup }) => ({ id, name, ageGroup })) ?? [NEW_GUEST],
  };
}

interface Props {
  weddingId: string;
  family?: Family;
  onClose(): void;
  onCreated?(family: Family): void;
}

export function FamilyDialog({ weddingId, family, onClose, onCreated }: Props) {
  const queryClient = useQueryClient();
  const [confirmingRemoval, setConfirmingRemoval] = useState(false);
  const form = useForm({ resolver: zodResolver(familySchema), defaultValues: toInput(family) });
  // keyName: o padrão "id" sobrescreveria o id do convidado.
  const guests = useFieldArray({ control: form.control, name: 'guests', keyName: 'key' });
  const { errors, isSubmitting } = form.formState;
  const basePath = `/weddings/${weddingId}/families`;

  const refresh = () => queryClient.invalidateQueries({ queryKey: ['weddings', weddingId] });
  const remove = useMutation({
    mutationFn: () => api(`${basePath}/${family?.id}`, { method: 'DELETE' }),
    onSuccess: async () => {
      await refresh();
      onClose();
    },
  });

  if (confirmingRemoval && family) {
    return (
      <ConfirmDialog title={`Remover ${family.name}?`} confirmLabel="Remover família" busy={remove.isPending}
        error={remove.error?.message} onConfirm={() => remove.mutate()} onClose={() => setConfirmingRemoval(false)}>
        <p>Os convidados e as respostas desta família serão apagados, e o link do convite para de funcionar.</p>
      </ConfirmDialog>
    );
  }

  return (
    <Dialog title={family ? 'Editar família' : 'Adicionar família'} onClose={onClose}>
      <form
        className="stack"
        noValidate
        onSubmit={submitTo(form, async (values) => {
          const saved = await api<Family>(family ? `${basePath}/${family.id}` : basePath, {
            method: family ? 'PUT' : 'POST',
            body: values,
          });
          await refresh();
          if (onCreated) onCreated(saved);
          else onClose();
        })}
      >
        <FormError message={errors.root?.message} />
        <TextField label="Nome da família" placeholder="Família Souza" error={errors.name?.message} {...form.register('name')} />
        <div className="field-row">
          <TextField label="WhatsApp (opcional)" type="tel" autoComplete="off" error={errors.contactPhone?.message} {...form.register('contactPhone')} />
          <TextField label="E-mail (opcional)" type="email" autoComplete="off" error={errors.contactEmail?.message} {...form.register('contactEmail')} />
        </div>
        <fieldset>
          <legend>Convidados</legend>
          <FormError message={errors.guests?.root?.message ?? errors.guests?.message} />
          {guests.fields.map((field, index) => (
            <div key={field.key} className="guest-fields">
              <TextField label="Nome" error={errors.guests?.[index]?.name?.message} {...form.register(`guests.${index}.name`)} />
              <SelectField label="Faixa etária" {...form.register(`guests.${index}.ageGroup`)}>
                {Object.entries(AGE_LABELS).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
              </SelectField>
              <Button variant="quiet" disabled={guests.fields.length === 1} aria-label={`Tirar convidado ${index + 1}`} onClick={() => guests.remove(index)}>Tirar</Button>
            </div>
          ))}
          {guests.fields.length < MAX_GUESTS && (
            <Button variant="secondary" onClick={() => guests.append(NEW_GUEST)}>Adicionar convidado</Button>
          )}
        </fieldset>
        <div className="actions">
          <Button type="submit" busy={isSubmitting}>Salvar família</Button>
          {family && <Button variant="danger" onClick={() => setConfirmingRemoval(true)}>Remover família</Button>}
        </div>
      </form>
    </Dialog>
  );
}
