# EverAfter

Plataforma para organizar casamentos. O casal monta a lista por família, envia um link de convite para cada uma e acompanha as confirmações. O convidado responde pelo celular, sem criar conta.

![Java](https://img.shields.io/badge/Java-21-4b57b5)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.1-2c6e55)
![React](https://img.shields.io/badge/React-19-6f7cd3)
![TypeScript](https://img.shields.io/badge/TypeScript-7-38429a)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17-575c82)

![Página inicial do EverAfter](docs/imagens/inicio.png)

## Telas

### Resumo das respostas

Cada flor é um convidado confirmado, cada botão verde é alguém que ainda não respondeu e cada círculo vazio é quem não vai. A contagem de adultos, crianças e bebês sai pronta para o buffet.

![Resumo com 37 pessoas confirmadas entre 61 convidados](docs/imagens/resumo.png)

### Convidados por família

Busca por nome, filtro por situação, restrições alimentares e recados no mesmo lugar.

![Lista de convidados agrupada por família](docs/imagens/convidados.png)

### Convite com link próprio

O link vai por WhatsApp, por e-mail ou copiado. Gerar um novo invalida o anterior.

![Janela para compartilhar o convite de uma família](docs/imagens/compartilhar.png)

### O que o convidado vê

| Convite | Confirmação de presença |
|:---:|:---:|
| <img src="docs/imagens/convite-celular.png" alt="Convite aberto no celular" width="300"> | <img src="docs/imagens/resposta-celular.png" alt="Formulário de confirmação no celular" width="300"> |

### Programação do dia

![Programação com cerimônia, aperitivos, jantar e pista de dança](docs/imagens/programacao.png)

<sub>Capturas da aplicação em execução, com nomes e dados fictícios.</sub>

## Funcionalidades

- Conta com confirmação de e-mail e recuperação de senha
- Vários casamentos por conta, com equipe e papéis (noivos e organização)
- Famílias, convidados e faixas etárias
- Convites por WhatsApp, e-mail ou link, com prazo de resposta
- Avisos para a equipe a cada resposta
- Exportação da lista em CSV
- Download dos dados da conta e exclusão da conta (LGPD)

## Tecnologias

| Parte | Tecnologia |
|---|---|
| Backend | Java 21, Spring Boot 4.1, Spring Security, Spring Data JPA, Flyway |
| Frontend | React 19, TypeScript, Vite, TanStack Query, React Hook Form, Zod |
| Banco | PostgreSQL 17 |
| Testes | JUnit, MockMvc, PostgreSQL embutido, Vitest |
| Infra | Docker Compose, Nginx, Mailpit (e-mail de teste) |

## Como rodar

Você precisa de **JDK 21**, **Node 22.12+** e **Docker**.

### 1. Preparar (só na primeira vez)

Na raiz do projeto:

```bash
java scripts/GerarEnv.java
```

Isso cria o `.env` com senhas e chaves aleatórias. Ele não vai para o Git.

### 2. Banco e backend (terminal 1)

```bash
docker compose up -d
cd backend
./gradlew bootRun
```

No Windows, use `gradlew.bat bootRun`. Está pronto quando aparecer `Started EverAfterApplication`.

### 3. Frontend (terminal 2)

```bash
cd frontend
npm install
npm run dev
```

### 4. Acessar

| O quê | Endereço |
|---|---|
| Plataforma | <http://localhost:5173> |
| E-mails de teste (Mailpit) | <http://localhost:8025> |
| Documentação da API (Swagger) | <http://localhost:8080/swagger-ui.html> |

Crie uma conta e abra o Mailpit: o e-mail de confirmação chega lá.

### Parar

`Ctrl + C` nos dois terminais e, na raiz, `docker compose down`. Os dados continuam salvos.

## API

A documentação interativa fica no Swagger, disponível só no ambiente de desenvolvimento.

![Documentação da API no Swagger](docs/imagens/swagger.png)

## Segurança

- Senhas com Argon2id e bloqueio após tentativas seguidas
- Token de acesso curto, só em memória, e renovação por cookie `HttpOnly` com detecção de reuso
- Cada casamento isolado: quem não participa recebe 404
- Telefones, e-mails de contato e restrições alimentares criptografados no banco (AES-256-GCM)
- Usuário do banco sem permissão de alterar o schema ou a auditoria
- As mesmas regras de validação no frontend e no backend

Detalhes, limites conhecidos e lista para publicar: [docs/SEGURANCA.md](docs/SEGURANCA.md).

## Testes

```bash
cd backend && ./gradlew test    # não precisa de Docker
```

```bash
cd frontend && npm test
```

Os testes do backend simulam ataques: acesso a dados de outro cliente, token roubado, JWT adulterado e força bruta.

## Estrutura

```text
backend/src/main/java/br/com/tacheon/
  account/       usuários, cadastro, senha, LGPD
  security/      login, tokens, limites de requisição
  wedding/       casamentos e permissões
  guest/         famílias, convidados, exportação CSV
  invite/        convites e resposta do convidado
  team/          equipe do casamento
  schedule/      programação do dia
  notification/  avisos
  email/         modelos e envio
  audit/         trilha de auditoria
  shared/        configuração, criptografia, erros, validação
frontend/src/    api, auth, components, lib, pages, styles
docker/          criação dos usuários do banco
docs/            segurança e imagens
scripts/         gerador do .env
```

Para mudar o banco, crie uma nova migração, como `V2__descricao.sql`, em `backend/src/main/resources/db/migration`. Nunca edite uma já aplicada.

## Problemas comuns

| Sintoma | Solução |
|---|---|
| `port is already allocated` na 5432 | Mude `DB_PORT` para `5433` no `.env` e repita o `docker compose up -d` |
| `deve ser uma chave Base64` | Falta o `.env`: rode `java scripts/GerarEnv.java` |
| `password authentication failed` | O banco foi criado com outro `.env`. `docker compose down -v` recria, **apagando os dados** |
| "Muitas tentativas" | O limite é de 15 chamadas de autenticação por minuto. Ajuste `RATE_LIMIT_AUTH` no `.env` |

## Próximos passos

- [ ] Login em duas etapas
- [ ] Publicação com HTTPS e backup automático
- [ ] Limite de requisições compartilhado entre instâncias (Redis)

## Autor

**Daniel Augusto**: [github.com/danielssaugusto](https://github.com/danielssaugusto)
