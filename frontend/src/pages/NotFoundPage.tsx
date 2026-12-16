import { Link } from 'react-router';
import { Brand } from '../components/layouts';

export function NotFoundPage() {
  return (
    <main className="page narrow stack">
      <Brand />
      <h1>Esta página não existe</h1>
      <p>O endereço pode ter mudado ou sido digitado errado.</p>
      <p>
        <Link to="/">Ir para o início</Link>
      </p>
    </main>
  );
}
