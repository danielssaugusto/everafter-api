import type { FieldValues, Path, UseFormReturn } from 'react-hook-form';
import { ApiError } from '../api/client';

/** Executa o envio e leva os erros do servidor para os campos correspondentes. */
export function submitTo<Input extends FieldValues, Output>(
  form: UseFormReturn<Input, unknown, Output>,
  action: (values: Output) => Promise<unknown>,
) {
  return form.handleSubmit(async (values) => {
    try {
      await action(values);
    } catch (error) {
      if (!(error instanceof ApiError)) throw error;
      for (const [field, message] of Object.entries(error.fieldErrors)) {
        form.setError(field.replace(/\[(\d+)]/g, '.$1') as Path<Input>, { message });
      }
      form.setError('root', { type: error.code, message: error.message });
    }
  });
}

/** O token vem depois do #, parte da URL que o navegador nunca envia ao servidor. */
export const tokenFromUrl = (): string => window.location.hash.slice(1);
