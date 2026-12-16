import { Link } from 'react-router';
import { useAuth } from '../auth/AuthContext';
import { Bloom } from '../components/Bloom';
import { Brand } from '../components/layouts';

export function LandingPage() {
  const { user } = useAuth();
  return (
    <div className="landing">
      <header className="topbar">
        <Brand />
        <nav aria-label="Principal">
          {user ? <Link to="/app">Meus casamentos</Link> : <Link to="/entrar">Entrar</Link>}
        </nav>
      </header>
      <main>
        <section className="hero">
          <div className="hero-text">
            <h1>Veja sua lista de convidados florescer</h1>
            <p>
              Cada flor é alguém que já confirmou. Monte as famílias, mande os convites por WhatsApp ou e-mail e
              acompanhe as respostas chegando.
            </p>
            <Link to={user ? '/app' : '/criar-conta'} className="button primary">
              {user ? 'Abrir meus casamentos' : 'Criar conta'}
            </Link>
          </div>
          <Bloom confirmed={128} pending={64} rejected={18} className="hero-bloom" />
        </section>
        <section className="explain" aria-label="Como funciona">
          <ol>
            <li>
              <h2>Monte as famílias</h2>
              <p>Um convite por família, com adultos, crianças e bebês contados separadamente para o buffet.</p>
            </li>
            <li>
              <h2>Compartilhe o link</h2>
              <p>Cada família recebe um link só dela. Se ele cair em mãos erradas, gere outro e o antigo para de abrir.</p>
            </li>
            <li>
              <h2>Receba as respostas</h2>
              <p>O convidado responde sem criar conta, informa restrições alimentares e você recebe um aviso.</p>
            </li>
          </ol>
        </section>
      </main>
    </div>
  );
}
