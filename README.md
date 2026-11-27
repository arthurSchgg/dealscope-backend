# DealScope Backend

API privada para pesquisar produtos, comparar ofertas e selecionar monitoramentos.

## Executar
Copie .env.example para .env e preencha POSTGRES_PASSWORD e DEALSCOPE_API_TOKEN (gere um token aleatório com pelo menos 32 caracteres). Execute:

```sh
docker compose up --build
```

API disponível em http://localhost:8080. Todas as rotas exigem o cabeçalho Authorization: Bearer <token>. Não publique a API sem HTTPS e não coloque o token em código frontend público. O Compose limita a exposição a localhost.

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

Pesquisa sobre catálogo persistido, sem consulta ao vivo a lojas. A identidade é marca + modelo + variante informados pela fonte; não é correspondência fuzzy. Preço em BRL, frete opcional (desconhecido não equivale a grátis). Alertas internos são gerados ao importar observações para produtos selecionados, sem duplicar quando o preço permanece igual. A coleta automática é opcional e depende de feeds HTTPS autorizados. E-mail, favoritos, login por usuário e integração frontend ainda não foram implementados. A busca em memória é destinada ao catálogo pessoal inicial; paginação SQL e conectores autorizados ficam para evolução.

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
