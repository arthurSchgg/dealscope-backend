# Deploy no Render e Neon

Use Docker, branch main, plano Free, região Ohio, e PostgreSQL Neon com TLS. Configure os segredos apenas na aba Environment do Render.

- SPRING_DATASOURCE_URL: JDBC PostgreSQL com sslmode=require (preferencialmente verify-full).
- SPRING_DATASOURCE_USERNAME e SPRING_DATASOURCE_PASSWORD: credenciais do Neon.
- DEALSCOPE_API_TOKEN: token aleatório privado, nunca no frontend.
- DEALSCOPE_OWNER_USERNAME: proprietário.
- DEALSCOPE_OWNER_INITIAL_PASSWORD: senha inicial aleatória de 16 a 72 bytes, armazenada exclusivamente no ambiente do servidor. A aplicação gera o hash BCrypt em memória; alternativamente configure DEALSCOPE_OWNER_PASSWORD_HASH e remova a senha inicial.
- DEALSCOPE_SECURE_COOKIE=true; SERVER_PORT=10000.
- SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE=3 e SPRING_DATASOURCE_HIKARI_MINIMUM_IDLE=0.

O frontend existente permanece servido na mesma origem até o repositório separado estar disponível. Para frontend independente, use proxy reverso de mesma origem para API, login e logout; não inclua o token de proprietário no JavaScript, nem libere CORS genérico.

No plano Free o serviço pode dormir sem tráfego; o agendador não é uma garantia de execução contínua. Configure fontes externas e SMTP apenas após validar credenciais e limites. O Neon inicia com banco vazio; Flyway aplica migrações no startup. Nenhum dado local é migrado automaticamente.
