# Segurança

## O que protege a aplicação

| Ameaça | Proteção | Onde |
|---|---|---|
| Vazamento de senhas | Argon2id | `SecurityConfig` |
| Força bruta | Bloqueio da conta após 8 erros e limite por IP | `AuthenticationService`, `RequestGuardFilter` |
| Roubo de sessão | Token de acesso de 10 min só em memória; refresh em cookie `HttpOnly` + `SameSite=Strict`, com rotação e detecção de reuso | `RefreshTokenService` |
| Sessão que sobrevive ao logout | Versão do token conferida no banco a cada requisição | `AccessTokenConverter` |
| Cliente ver dados de outro (IDOR) | Toda rota passa por `WeddingAccess`; quem não participa recebe 404 | `WeddingAccess` |
| Vazamento do banco | Telefones, e-mails de convidados e restrições alimentares em AES-256-GCM; tokens só como hash | `FieldCipher`, `InviteLinks` |
| Descobrir quem tem conta | Cadastro, login e recuperação respondem igual | `RegistrationService` |
| XSS | React escapa o conteúdo; CSP sem scripts externos nem inline | `nginx.conf` |
| CSRF | `SameSite=Strict` e cabeçalho obrigatório; CORS fechado | `AuthController` |
| SQL injection | Consultas sempre parametrizadas | repositories |
| Mass assignment | DTOs de entrada; campo desconhecido é recusado | `*Dtos`, `application.yml` |
| Fórmula maliciosa no CSV | Células neutralizadas | `GuestCsvExporter` |
| Token em logs | Tokens no fragmento da URL ou em cabeçalho | `EverAfterProperties` |
| Abuso pelo banco | Usuário da aplicação sem permissão de alterar o schema nem a auditoria | `V1__schema_inicial.sql` |

A validação existe no frontend (Zod) e no backend (Bean Validation) com as mesmas regras. A do frontend ajuda quem preenche; a do backend é a que protege.

## Antes de publicar

- [ ] HTTPS na frente do Nginx, `APP_PUBLIC_URL` com `https://` e `SECURE_COOKIES=true`.
- [ ] Se houver balanceador ou CDN, configurar `set_real_ip_from` no Nginx. Sem isso, todos os visitantes dividem o mesmo limite de requisições.
- [ ] SMTP real: `MAIL_*` no `.env`, `MAIL_AUTH=true`, `MAIL_STARTTLS=true` e `CONTAINER_MAIL_HOST` com o servidor.
- [ ] Segredos novos, diferentes dos de desenvolvimento, em um cofre. Perder a `ENCRYPTION_KEY` torna ilegíveis os dados criptografados.
- [ ] Backup automático do banco, com a restauração testada.
- [ ] Política de privacidade e termos de uso (LGPD), com prazo para apagar a auditoria, que guarda IPs.
- [ ] Fixar a versão das imagens Docker e ativar o Dependabot.

## Limites conhecidos

- **Não há segundo fator (MFA).** É a próxima melhoria recomendada.
- O limite por IP fica na memória de cada instância. Com mais de uma instância da API, mova o `RateLimiter` para o Redis. O bloqueio de conta já funciona com várias.
- Um e-mail que falha após 4 tentativas vai para o log e não é reenviado sozinho. Para garantia de entrega, use uma fila.
- Nomes de convidados e recados não são criptografados no banco, porque a busca depende dos nomes.
- Trocar a `ENCRYPTION_KEY` com dados existentes exige uma rotina de recriptografia, que ainda não existe.
- Nenhum sistema é inviolável: faça um pentest independente antes de guardar dados de clientes reais.
