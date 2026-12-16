# EverAfter

Plataforma para organizar casamentos: convidados por família, convites com link próprio, confirmação de presença sem cadastro, programação do dia e equipe com papéis.

| Parte | Tecnologia |
|---|---|
| Backend | Java 21, Spring Boot 4.1, Spring Security, JPA, Flyway |
| Frontend | React 19, TypeScript, Vite, React Hook Form, Zod |
| Banco | PostgreSQL 17 |
| Infra | Docker Compose, Nginx, Mailpit (e-mail de teste) |

## Como rodar (desenvolvimento)

Você precisa de **JDK 21**, **Node 22.12+** e **Docker**. Use três terminais, todos a partir da raiz do projeto.

### 1. Segredos (uma única vez)

```bash
java scripts/GerarEnv.java
```

Cria o `.env` com senhas e chaves aleatórias. Ele não vai para o Git.

### 2. Banco de dados

```bash
docker compose up -d
```

Sobe o PostgreSQL (porta 5432) e o Mailpit. Na primeira vez, cria o banco e os dois usuários. As tabelas são criadas pelo Flyway quando o backend sobe.

### 3. Backend

```bash
cd backend
./gradlew bootRun          # Windows: gradlew.bat bootRun
```

- API: <http://localhost:8080>
- Documentação (Swagger): <http://localhost:8080/swagger-ui.html>

### 4. Frontend

```bash
cd frontend
npm install
npm run dev
```

Abra <http://localhost:5173>.

### 5. Primeiro acesso

1. Crie uma conta em <http://localhost:5173/criar-conta>.
2. Abra <http://localhost:8025> (Mailpit): todos os e-mails locais caem lá.
3. Clique no link de confirmação e entre.

## Rodar tudo em Docker

```bash
docker compose --profile full up -d --build
```

Use no lugar dos passos 3 e 4. O endereço é o mesmo: <http://localhost:5173>.

## Testes

```bash
cd backend && ./gradlew test     # sobe um PostgreSQL embutido; não precisa de Docker
cd frontend && npm test
```

## Problemas comuns

| Sintoma | Solução |
|---|---|
| `password authentication failed` | O volume do banco é de um `.env` antigo. `docker compose down -v` recria o banco, **apagando os dados**. |
| Porta 5432 ocupada | Mude `DB_PORT` no `.env` e rode `docker compose up -d` de novo. |
| A API não sobe e cita `deve ser uma chave Base64` | Falta o `.env`. Rode o passo 1. |
| `Cannot find a Java installation` | Instale o JDK 21. |
| "Muitas tentativas" ao testar | São 15 chamadas de autenticação por minuto. Ajuste `RATE_LIMIT_AUTH` no `.env`. |

## Estrutura

```text
backend/src/main/java/br/com/tacheon/
  account/       usuários, cadastro, senha, LGPD
  security/      login, tokens, limites de requisição
  wedding/       casamentos e permissões (WeddingAccess)
  guest/         famílias, convidados, exportação CSV
  invite/        convites e resposta do convidado
  team/          equipe do casamento
  schedule/      programação do dia
  notification/  avisos
  email/         modelos e envio
  audit/         trilha de auditoria
  shared/        configuração, criptografia, erros, validação
backend/src/main/resources/db/migration/   schema versionado
frontend/src/
  api/  auth/  components/  lib/  pages/  styles/
```

Cada pasta reúne controller, service, repository e entidade de um assunto. Para mudar o banco, crie `V2__descricao.sql`; nunca edite uma migração já aplicada.

As proteções, os limites conhecidos e a lista para publicar estão em [docs/SEGURANCA.md](docs/SEGURANCA.md).
