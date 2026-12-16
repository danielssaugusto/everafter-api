import {
  type ButtonHTMLAttributes,
  type InputHTMLAttributes,
  type ReactNode,
  type SelectHTMLAttributes,
  type TextareaHTMLAttributes,
  useEffect,
  useId,
  useRef,
} from 'react';

type ButtonProps = ButtonHTMLAttributes<HTMLButtonElement> & {
  variant?: 'primary' | 'secondary' | 'quiet' | 'danger';
  busy?: boolean;
};

export function Button({ variant = 'primary', busy = false, className = '', disabled, children, ...props }: ButtonProps) {
  return (
    <button type="button" className={`button ${variant} ${className}`} disabled={disabled || busy} aria-busy={busy} {...props}>
      {children}
    </button>
  );
}

interface FieldProps {
  label: string;
  error?: string;
  hint?: string;
}

function Field({ label, error, hint, render }: FieldProps & { render(id: string, describedBy?: string): ReactNode }) {
  const id = useId();
  const note = error ?? hint;
  return (
    <div className={`field ${error ? 'invalid' : ''}`}>
      <label htmlFor={id}>{label}</label>
      {render(id, note ? `${id}-note` : undefined)}
      {note && (
        <p id={`${id}-note`} className={error ? 'field-error' : 'field-hint'}>
          {note}
        </p>
      )}
    </div>
  );
}

export function TextField({ label, error, hint, ...input }: FieldProps & InputHTMLAttributes<HTMLInputElement>) {
  return (
    <Field
      {...{ label, error, hint }}
      render={(id, describedBy) => <input id={id} aria-invalid={!!error} aria-describedby={describedBy} {...input} />}
    />
  );
}

export function TextAreaField({ label, error, hint, ...input }: FieldProps & TextareaHTMLAttributes<HTMLTextAreaElement>) {
  return (
    <Field
      {...{ label, error, hint }}
      render={(id, describedBy) => <textarea id={id} rows={4} aria-invalid={!!error} aria-describedby={describedBy} {...input} />}
    />
  );
}

export function SelectField({ label, error, hint, children, ...input }: FieldProps & SelectHTMLAttributes<HTMLSelectElement>) {
  return (
    <Field
      {...{ label, error, hint }}
      render={(id, describedBy) => (
        <select id={id} aria-invalid={!!error} aria-describedby={describedBy} {...input}>
          {children}
        </select>
      )}
    />
  );
}

export function Notice({ tone = 'info', children }: { tone?: 'info' | 'error' | 'success'; children: ReactNode }) {
  return (
    <div className={`notice ${tone}`} role={tone === 'error' ? 'alert' : 'status'}>
      {children}
    </div>
  );
}

export function FormError({ message }: { message?: string }) {
  return message ? <Notice tone="error">{message}</Notice> : null;
}

export function Loading() {
  return (
    <p className="loading" role="status">
      Carregando
    </p>
  );
}

export function QueryError({ error, retry }: { error: Error; retry(): void }) {
  return (
    <Notice tone="error">
      <p>{error.message}</p>
      <Button variant="secondary" onClick={retry}>
        Tentar de novo
      </Button>
    </Notice>
  );
}

/** O elemento nativo já cuida do foco preso, da tecla Esc e do fundo inativo. */
export function Dialog({ title, onClose, children }: { title: string; onClose(): void; children: ReactNode }) {
  const ref = useRef<HTMLDialogElement>(null);
  const titleId = useId();
  useEffect(() => {
    const dialog = ref.current;
    dialog?.showModal();
    return () => dialog?.close();
  }, []);
  return (
    <dialog
      ref={ref}
      aria-labelledby={titleId}
      onCancel={(event) => {
        event.preventDefault();
        onClose();
      }}
    >
      <header className="dialog-header">
        <h2 id={titleId}>{title}</h2>
        <Button variant="quiet" onClick={onClose}>
          Fechar
        </Button>
      </header>
      {children}
    </dialog>
  );
}

interface ConfirmDialogProps {
  title: string;
  confirmLabel: string;
  busy: boolean;
  error?: string;
  onConfirm(): void;
  onClose(): void;
  children: ReactNode;
}

export function ConfirmDialog({ title, confirmLabel, busy, error, onConfirm, onClose, children }: ConfirmDialogProps) {
  return (
    <Dialog title={title} onClose={onClose}>
      <div className="stack">
        <FormError message={error} />
        {children}
        <div className="actions">
          <Button variant="danger" busy={busy} onClick={onConfirm}>
            {confirmLabel}
          </Button>
          <Button variant="secondary" onClick={onClose}>
            Voltar
          </Button>
        </div>
      </div>
    </Dialog>
  );
}
