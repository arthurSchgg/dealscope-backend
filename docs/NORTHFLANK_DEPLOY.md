# Deploy do DealScope: Northflank + Neon

O backend continua em Java 21/Spring Boot com Docker. O frontend separado é publicado na Vercel. Use o projeto Neon existente (`dealscope`, PostgreSQL 17). Não crie um segundo banco nem migre dados automaticamente.

## Northflank

1. Em https://app.northflank.com/, use uma conta elegível e um projeto no plano Sandbox, se disponível. Revise limites do plano e não habilite recursos pagos sem autorização.
2. Conecte o repositório privado `arthurSchgg/dealscope-backend` pelo fluxo oficial de autorização do GitHub.
3. Crie um **Combined service**, nome `dealscope-backend`, branch `main`, build Dockerfile no diretório raiz (`/Dockerfile`, contexto `/`).
4. Use uma instância dentro dos recursos gratuitos disponíveis. Exponha a porta interna HTTP 8080 via HTTPS gerenciado pela plataforma. Configure verificação de saúde TCP na porta 8080, se disponível.
5. Preencha as variáveis de runtime abaixo diretamente no painel. Não coloque credenciais nos argumentos de build, GitHub, frontend ou chat.

| Variável | Configuração |
| --- | --- |
| SPRING_DATASOURCE_URL | JDBC PostgreSQL do Neon: jdbc:postgresql://HOST/dealscope?sslmode=verify-full |
| SPRING_DATASOURCE_USERNAME | Role do projeto Neon |
| SPRING_DATASOURCE_PASSWORD | Senha da role |
| DEALSCOPE_API_TOKEN | Segredo aleatório forte de pelo menos 32 caracteres |
| DEALSCOPE_OWNER_USERNAME | owner (ou nome escolhido) |
| DEALSCOPE_OWNER_INITIAL_PASSWORD | Segredo de 16 a 72 bytes, aleatório e privado |
| DEALSCOPE_SECURE_COOKIE | true |
| SERVER_PORT | 8080 |
| SERVER_FORWARD_HEADERS_STRATEGY | framework (apenas atrás do proxy confiável da plataforma) |
| SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE | 3 |
| SPRING_DATASOURCE_HIKARI_MINIMUM_IDLE | 0 |
| JAVA_TOOL_OPTIONS | -XX:MaxRAMPercentage=55.0 -XX:+UseSerialGC |
| DEALSCOPE_LIVE_REFRESH_ENABLED | false |
| DEALSCOPE_EMAIL_ENABLED | false |

Use o hostname direto do banco Neon e credenciais específicas do projeto. Não reutilize uma senha pessoal. O hash BCrypt configurado por DEALSCOPE_OWNER_PASSWORD_HASH é uma alternativa à senha inicial. Após confirmar o funcionamento, configure as fontes autorizadas e os limites antes de habilitar a coleta e o SMTP.

## Verificar o backend

Acompanhe build e logs até o serviço ficar saudável. O Dockerfile executa os testes Java no build; Flyway aplica as migrações ao iniciar. Confirme HTTPS, GET /login (200), API protegida (GET /api/v1/dashboard sem sessão retorna 401), login/logout e acesso autenticado ao dashboard. Não exponha segredos em capturas ou logs. A disponibilidade contínua depende do plano, recursos e operação do serviço.

## Vercel

Depois de confirmar a URL HTTPS real do backend, configure BACKEND_ORIGIN no projeto do frontend (origem completa, sem caminho). O frontend encaminha API/login/logout por uma função de proxy da mesma origem, mantendo sessão e CSRF. Não publique o token Bearer no frontend. Faça deploy e valide os fluxos de autenticação e monitoramento.

O render.yaml legado fica disponível apenas para compatibilidade; não crie serviços Render para esta arquitetura. Nenhum provisionamento Northflank é realizado automaticamente por este documento.

Referências oficiais:
- https://northflank.com/docs/v1/application/getting-started/build-and-deploy-your-code
- https://northflank.com/docs/v1/application/network/configure-ports
