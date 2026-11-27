# DealScope Backend

API privada para pesquisar produtos, comparar ofertas e selecionar monitoramentos.

## Executar
Copie .env.example para .env e preencha POSTGRES_PASSWORD e DEALSCOPE_API_TOKEN (gere um token aleatório com pelo menos 32 caracteres). Execute:

```sh
docker compose up --build
```

API disponível em http://localhost:8080. A API aceita Authorization: Bearer <token> ou sessão autenticada do navegador com CSRF nas mutações. O login privado usa um hash BCrypt configurado no ambiente. Não publique a API sem HTTPS e não coloque o token em código frontend público. O Compose limita a exposição a localhost.

## API v1

| Método | Rota | Função |
| --- | --- | --- |
| POST | /api/v1/observations | Importar observação autorizada de uma loja |
| POST | /api/v1/products/search | Pesquisa exata ou ampla com filtros |
| GET | /api/v1/products/{id} | Produto e ofertas |
| GET | /api/v1/products/{id}/history | Histórico de até 500 alterações |
| GET/POST | /api/v1/monitors | Listar/criar monitoramentos |
| PUT/DELETE | /api/v1/monitors/{id} | Editar, pausar ou excluir |
| GET | /api/v1/notifications | Últimos 100 alertas |
| PATCH | /api/v1/notifications/{id}/read | Marcar como lido |

OpenAPI JSON: /v3/api-docs (autenticado). Swagger UI também protegido; use um cliente que inclua o cabeçalho Bearer nas requisições de documentação.

Exemplo de pesquisa: {"query":"mouse","exact":false,"brands":["Havit"],"maxPrice":100,"specifications":{"wireless":"true"}}.
Exemplo de observação manual: {"product":{"name":"Modelo X","brand":"Marca","model":"X","category":"mouse","variant":"preto","specifications":{"wireless":"true"}},"store":"loja-exemplo","externalId":"sku-1","url":"https://example.com/product","price":99.90,"available":true}.

## Estado do MVP

Pesquisa local sobre catálogo persistido e fluxo separado de descoberta externa, quando configurado. A identidade é marca + modelo + variante informados pela fonte; não é correspondência fuzzy. Preço em BRL, frete opcional (desconhecido não equivale a grátis). Alertas internos são gerados ao importar observações para produtos selecionados, sem duplicar quando o preço permanece igual. A coleta automática é opcional e depende de feeds HTTPS autorizados. Favoritos e entrega SMTP opcional foram adicionados. Login privado de usuário único, dashboard e frontend de mesma origem foram adicionados. A seleção de ofertas por preço ocorre no banco, com carregamento em lote de produtos e especificações; os filtros textuais ainda são executados em memória. Paginação SQL completa fica para evolução.

## Testes
`mvn test` com Java 21. Teste de integração H2 não valida a migração PostgreSQL; execute o Compose para validar o schema real.

## Coleta autorizada de ofertas

O adaptador inicial consome um feed HTTPS JSON normalizado em BRL, fornecido por uma integração autorizada. Não é um conector nativo de Pichau, KaBuM, Amazon ou Mercado Livre. Configure no .env a URL, o identificador de loja e o token do feed, se necessário; nunca adicione credenciais ao repositório. Sem URL, nenhuma fonte é consultada. Para múltiplos feeds, sobrescreva a lista dealscope.integration.feeds por configuração Spring externa.

Formato do feed (exemplo fictício, não uma oferta real):
```json
[
  {"product":{"name":"Modelo X","brand":"Marca","model":"X","category":"mouse","variant":"preto","specifications":{"wireless":"true"}},"externalId":"sku-1","url":"https://example.com/product","price":99.90,"shipping":null,"available":true}
]
```

- GET /api/v1/integrations/status: fontes configuradas e resultado da última execução (em memória).
- POST /api/v1/integrations/refresh?monitoredOnly=false: importação explícita para descoberta de produtos.
- POST /api/v1/integrations/refresh: atualiza exclusivamente modelos monitorados.
- DEALSCOPE_COLLECTION_ENABLED=true habilita o scheduler, com intervalo padrão de 1 hora após cada execução. A coleta consulta os feeds, mas só importa ofertas dos produtos selecionados.
- Limites: 5 MiB e 5000 registros por feed; timeouts, sem redirecionamentos; execução única por processo. Configure somente endpoints de confiança. Uma oferta ausente do feed não é automaticamente marcada como indisponível; o fornecedor deve informar available=false. Não há garantia de cobertura ou atualização sem uma fonte autorizada.

## Favoritos e e-mail

- GET /api/v1/favorites: lista produtos favoritados.
- PUT /api/v1/favorites/{productId}: salva um favorito sem criar monitoramento.
- DELETE /api/v1/favorites/{productId}: remove favorito.

A entrega por SMTP é desativada por padrão. Para habilitar, configure DEALSCOPE_EMAIL_ENABLED=true e as variáveis SMTP, remetente e destinatário no .env. O serviço exige SMTP autenticado com STARTTLS, por padrão porta 587. A cada 5 minutos reúne até 50 alertas pendentes, inclusive alertas antigos ainda não enviados. Após a confirmação do envio, grava email_sent_at. Em falha, mantém pendente para nova tentativa; a entrega é pelo menos uma vez, podendo ocorrer duplicação se a aplicação cair entre o envio SMTP e a gravação. Destinado a uma única instância. Nenhum e-mail real é enviado sem configuração explícita.

## Descoberta externa (SerpApi e Mercado Livre)

Configure somente credenciais autorizadas de conta elegível. SerpApi: https://serpapi.com/google-shopping-api e https://serpapi.com/google-product-api. Mercado Livre: https://developers.mercadolivre.com.br/itens-e-buscas. O token ML deve ter permissão de leitura; expira e precisa ser renovado externamente, não há OAuth automático nesta versão.

- GET /api/v1/live/sources: indica fontes configuradas e contador local de chamadas.
- POST /api/v1/live/search: {"query":"Havit Houyi M4 Pro X","exact":true,"maxPrice":200,"sources":["GOOGLE_SHOPPING"]}. Filtros de marca por título, loja, preço e termos; correspondência textual não prova a variante. Para pesquisas amplas use exact=false e termos de busca. Resultados Google agrupados por ID do catálogo; Mercado Livre por anúncio. Filtros de loja/preço Google se referem à oferta resumida e podem excluir outras ofertas existentes.
- GET /api/v1/live/products/{source}/{remoteId}: detalhes, ofertas disponíveis na fonte e identificador temporário de prévia. Confirme manualmente modelo, variante e cada loja; Google IDs não garantem variante.
- POST /api/v1/live/previews/{id}/confirm: {"product":{"name":"Nome conferido","brand":"Marca","model":"Modelo","category":"mouse","variant":"preto","specifications":{}},"offerKeys":["chave retornada na prévia"]}. Importa somente ofertas escolhidas e vincula identificadores externos. Não cria monitoramento.
- POST /api/v1/monitors: cria acompanhamento do produto confirmado.
- DEALSCOPE_LIVE_REFRESH_ENABLED=true habilita atualização de vínculos de monitoramentos ativos. Cada vínculo é elegível a cada 24h; até 3 grupos por ciclo de uma hora. Não troca automaticamente variantes ou adiciona lojas não conferidas. Oferta ausente fica com data anterior, não é tratada como indisponível. A chave de oferta Google usa loja e URL sem parâmetros comuns de rastreamento; mudanças de URL podem exigir nova confirmação.
- Cache local de busca por 30 minutos e prévia de 15 minutos; quota persistida em PostgreSQL (200 tentativas mensais por fonte por padrão, UTC). O limite local é conservador e não substitui limites/cobrança da conta externa. Nenhuma consulta sem credencial. Nenhuma fonte é ativada automaticamente.
- Preços de BRL e dados indexados, não garantia de estoque, preço final ou frete. Na API de catálogo, available significa anúncio observado para fontes externas; stockStatus=UNKNOWN quando não confirmado. A URL das lojas não é acessada pelo backend. Não há scraping direto.
- Não há conectores individuais para Pichau, KaBuM, Amazon ou Terabyte; podem aparecer via Google Shopping. Especificações e identificação de variantes exigem conferência. Busca externa não tem cobertura universal. Testes e credenciais reais ainda precisam de homologação.

## Workspace web e dashboard

O frontend está em src/main/resources/static e usa a API real. Não guarda o token Bearer em JavaScript ou localStorage. Sessão com cookie HttpOnly, SameSite Strict, expiração de 30 minutos de inatividade e proteção CSRF. Login privado em /login, sem cadastro aberto. O hash BCrypt deve ser configurado localmente; o acesso via Bearer continua separado e stateless.

- GET /api/v1/dashboard: métricas persistidas, últimos monitoramentos ativos e alertas.
- GET /api/v1/session: identidade e token CSRF para o navegador.
- A interface inclui pesquisa local/externa, confirmação manual de ofertas, monitoramentos agrupados, favoritos, histórico em gráfico por oferta e tabela, notificações e status das integrações.

Veja [instalação e homologação local](docs/LOCAL_SETUP.md). A interface foi implementada sem dependências JS externas, com paleta monocromática aprovada e fontes de fallback; não é uma reprodução integral do protótipo. Ainda não foi testada em navegador com backend executando. Não há deploy remoto.

### Finalização local
- GET /api/v1/monitors/details: monitoramentos com seus produtos, em lote.
- GET /api/v1/live/refresh/status e POST /api/v1/live/refresh: estado e atualização manual de vínculos ativos elegíveis, usando a mesma janela de 24h, limite de três grupos e trava do scheduler.
- Gráfico por oferta com períodos de 7, 30 e 90 dias ou todos os registros disponíveis, sem dados inventados.
- Login limitado a dez tentativas em cinco minutos por instância (contador em memória para uso pessoal); não substitui proteção de borda para deploy público.


## Hospedagem atual

Arquitetura escolhida: **Vercel (frontend), Northflank (backend), Neon (PostgreSQL)**. Consulte [o guia Northflank](docs/NORTHFLANK_DEPLOY.md). Os arquivos Render legados não precisam ser utilizados.
