# Executar e homologar localmente

## Pré-requisitos
- Docker Desktop com Docker Compose v2.
- Opcionalmente Java 21 e Maven 3.9+ para execução fora do Docker.
- Python 3 somente para o smoke test.

Use a branch feat/backend-core enquanto o PR #1 estiver em revisão.

```sh
git clone https://github.com/arthurSchgg/dealscope-backend.git
cd dealscope-backend
git switch feat/backend-core
```

Copie .env.example para .env. Defina uma senha aleatória forte do PostgreSQL e um token de API aleatório (32 caracteres no mínimo). Não reutilize credenciais pessoais. Para o login do navegador, gere um hash BCrypt localmente. Por exemplo, se tiver o utilitário htpasswd instalado:

```sh
htpasswd -nBC 12 owner
```

Digite a senha apenas quando o programa pedir. Copie somente a parte do hash depois de owner: para DEALSCOPE_OWNER_PASSWORD_HASH no .env. Use aspas simples em torno do hash no .env para preservar os caracteres $. Defina DEALSCOPE_OWNER_USERNAME=owner ou outro identificador local. Não compartilhe senha, token ou hash. Se não configurar hash, o login web fica desabilitado, mas o Bearer continua disponível.

```sh
docker compose up --build
```

A imagem executa mvn package (incluindo os testes) antes de iniciar. A aplicação valida as migrações Flyway no PostgreSQL. Abra http://127.0.0.1:8080 e entre com o usuário configurado e a senha original. A API e o frontend são servidos na mesma origem; não exponha a porta fora do computador. Não há dados fictícios carregados automaticamente.

## Integrações opcionais
- SerpApi: consulte a documentação e o limite de uma conta elegível; use DEALSCOPE_SERPAPI_KEY. Não ative cobrança adicional sem autorização. A busca e a prévia consomem chamadas.
- Mercado Livre: token autorizado de leitura em DEALSCOPE_ML_ACCESS_TOKEN; a renovação ainda é externa.
- Feeds: configure somente fontes autorizadas.
- SMTP: configure servidor, remetente, destinatário e credenciais autorizados. Habilite apenas quando estiver pronto para receber alertas.
- Refresh automático externo: DEALSCOPE_LIVE_REFRESH_ENABLED=true. Por padrão fica desligado.

Depois de editar as variáveis, execute docker compose up -d --build. A página Configurações mostra as fontes e o consumo registrado. A pesquisa local não consome APIs. A cobertura e a disponibilidade dos produtos dependem das fontes externas.

## Validar
```sh
docker compose ps
docker compose logs api
```
Confirme que o contêiner API permanece em execução e que o Flyway validou as migrações. Faça login e teste pesquisa local, painel vazio, favoritos e monitoramentos após importar uma observação de teste. Opcionalmente execute mvn test com Java 21. Para o smoke test, exporte DEALSCOPE_API_TOKEN apenas na sessão local do terminal e execute python scripts/smoke.py; ele verifica API e autorização sem alterar dados nem consultar lojas. Não poste saída de logs com credenciais.

## Publicação
Ainda não há deploy remoto. Antes de expor o sistema: configure HTTPS, DEALSCOPE_SECURE_COOKIE=true, controle de tentativas de login (por exemplo, no proxy), backups PostgreSQL, gestão de segredos e teste das integrações. A arquitetura inicial é single-instance. Não habilite acesso público nem planos pagos sem avaliar esses requisitos. O frontend atual usa fontes locais de fallback e histórico gráfico por oferta e tabela; a fidelidade completa do protótipo permanece uma melhoria visual.
