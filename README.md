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

Pesquisa sobre catálogo persistido, sem consulta ao vivo a lojas. A identidade é marca + modelo + variante informados pela fonte; não é correspondência fuzzy. Preço em BRL, frete opcional (desconhecido não equivale a grátis). Alertas internos são gerados ao importar observações para produtos selecionados, sem duplicar quando o preço permanece igual. Não há coleta automática, scheduler ativo, e-mail, favoritos, login por usuário ou integração frontend. A busca em memória é destinada ao catálogo pessoal inicial; paginação SQL e conectores autorizados ficam para evolução.

## Testes
`mvn test` com Java 21. Teste de integração H2 não valida a migração PostgreSQL; execute o Compose para validar o schema real.
