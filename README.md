# DealScope Backend

Private API for searching products, comparing offers, and managing price monitors.

## Running

Copy `.env.example` to `.env` and fill in `POSTGRES_PASSWORD` and `DEALSCOPE_API_TOKEN` (generate a random token with at least 32 characters). Run:

```sh
docker compose up --build
```

The API is available at `http://localhost:8080`. It accepts `Authorization: Bearer <token>` or an authenticated browser session with CSRF protection on mutations. Private login uses a BCrypt hash configured in the environment. Do not expose the API publicly without HTTPS and never put the token in public frontend code. Compose restricts exposure to `localhost`.

## API v1

| Method | Route | Purpose |
| --- | --- | --- |
| POST | `/api/v1/observations` | Import an authorized store observation |
| POST | `/api/v1/products/search` | Exact or broad search with filters |
| GET | `/api/v1/products/{id}` | Product and offers |
| GET | `/api/v1/products/{id}/history` | History of up to 500 changes |
| GET/POST | `/api/v1/monitors` | List/create monitors |
| PUT/DELETE | `/api/v1/monitors/{id}` | Edit, pause, or delete |
| GET | `/api/v1/notifications` | Last 100 alerts |
| PATCH | `/api/v1/notifications/{id}/read` | Mark as read |

OpenAPI JSON: `/v3/api-docs` (authenticated). Swagger UI is also protected; use a client that includes the `Bearer` header on documentation requests.

Search example: `{"query":"mouse","exact":false,"brands":["Havit"],"maxPrice":100,"specifications":{"wireless":"true"}}`.
Manual observation example: `{"product":{"name":"Modelo X","brand":"Marca","model":"X","category":"mouse","variant":"preto","specifications":{"wireless":"true"}},"store":"loja-exemplo","externalId":"sku-1","url":"https://example.com/product","price":99.90,"available":true}`.

## MVP Status

Local search over the persisted catalog and a separate external discovery flow when configured. Identity is `brand + model + variant` provided by the source; it does not use fuzzy matching. Prices are in BRL, shipping is optional (unknown does not mean free). Internal alerts are generated when importing observations for selected products, without duplicating when the price remains unchanged. Automated collection is optional and depends on authorized HTTPS feeds. Favorites and optional SMTP email delivery have been added. Single-user private login, dashboard, and same-origin frontend have been added. Offer selection by price runs in the database with batch loading of products and specifications; text filters still run in memory. Full SQL pagination is left for future iterations.

## Tests

`mvn test` with Java 21. The H2 integration test does not validate PostgreSQL migrations; run Compose to validate the real schema.

## Authorized Offer Collection

The initial adapter consumes a normalized BRL JSON HTTPS feed provided by an authorized integration. It is not a native connector for Pichau, KaBuM, Amazon, or Mercado Livre. Configure the feed URL, store identifier, and token in `.env` if needed; never commit credentials to the repository. Without a URL, no source is queried. For multiple feeds, override the `dealscope.integration.feeds` list via external Spring configuration.

Feed format (fictitious example, not a real offer):
```json
[
  {"product":{"name":"Modelo X","brand":"Marca","model":"X","category":"mouse","variant":"preto","specifications":{"wireless":"true"}},"externalId":"sku-1","url":"https://example.com/product","price":99.90,"shipping":null,"available":true}
]
```

- `GET /api/v1/integrations/status`: configured sources and last execution result (in memory).
- `POST /api/v1/integrations/refresh?monitoredOnly=false`: explicit import for product discovery.
- `POST /api/v1/integrations/refresh`: updates only monitored models.
- `DEALSCOPE_COLLECTION_ENABLED=true` enables the scheduler, with a default 1-hour interval after each run. Collection queries the feeds, but only imports offers for selected products.
- Limits: 5 MiB and 5,000 records per feed; timeouts, no redirects; single execution per process. Configure only trusted endpoints. An offer missing from a feed is not automatically marked unavailable; the provider must report `available=false`. There is no coverage or freshness guarantee without an authorized source.

## Favorites and Email

- `GET /api/v1/favorites`: lists favorited products.
- `PUT /api/v1/favorites/{productId}`: saves a favorite without creating a monitor.
- `DELETE /api/v1/favorites/{productId}`: removes a favorite.

SMTP delivery is disabled by default. To enable it, set `DEALSCOPE_EMAIL_ENABLED=true` and configure SMTP, sender, and recipient variables in `.env`. The service requires authenticated SMTP with STARTTLS, defaulting to port 587. Every 5 minutes it gathers up to 50 pending alerts, including older unsent alerts. After send confirmation, it records `email_sent_at`. On failure, it keeps them pending for retry; delivery is at-least-once, so duplicates may occur if the app crashes between SMTP send and database write. Intended for single-instance deployment. No real email is sent without explicit configuration.

## External Discovery (SerpApi and Mercado Livre)

Configure only authorized credentials for an eligible account. SerpApi: https://serpapi.com/google-shopping-api and https://serpapi.com/google-product-api. Mercado Livre: https://developers.mercadolivre.com.br/itens-e-buscas. The ML token must have read permission; it expires and must be renewed externally, as there is no automatic OAuth in this version.

- `GET /api/v1/live/sources`: shows configured sources and local call counter.
- `POST /api/v1/live/search`: `{"query":"Havit Houyi M4 Pro X","exact":true,"maxPrice":200,"sources":["GOOGLE_SHOPPING"]}`. Brand filters by title, store, price, and terms; text matching does not prove variant identity. For broad searches use `exact=false` and search terms. Google results are grouped by catalog ID; Mercado Livre by listing. Google store/price filters refer to the summary offer and may exclude other existing offers.
- `GET /api/v1/live/products/{source}/{remoteId}`: details, available offers at the source, and a temporary preview identifier. Manually verify model, variant, and each store; Google IDs do not guarantee variant.
- `POST /api/v1/live/previews/{id}/confirm`: `{"product":{"name":"Verified Name","brand":"Brand","model":"Model","category":"mouse","variant":"black","specifications":{}},"offerKeys":["key returned in preview"]}`. Imports only chosen offers and links external identifiers. Does not create a monitor.
- `POST /api/v1/monitors`: creates monitoring for the confirmed product.
- `DEALSCOPE_LIVE_REFRESH_ENABLED=true` enables refreshing links for active monitors. Each link is eligible every 24h; up to 3 groups per 1-hour cycle. Does not automatically switch variants or add unverified stores. Missing offers retain their previous timestamp and are not treated as unavailable. Google offer keys use store and URL without common tracking parameters; URL changes may require re-confirmation.
- Local search cache for 30 minutes and preview cache for 15 minutes; quota persisted in PostgreSQL (200 monthly attempts per source by default, UTC). The local limit is conservative and does not replace external account limits/billing. No queries run without credentials. No source is enabled automatically.
- Prices in BRL and indexed data, with no guarantee of stock, final price, or shipping. In the catalog API, `available` indicates an observed listing for external sources; `stockStatus=UNKNOWN` when unconfirmed. Store URLs are not fetched by the backend. No direct scraping.
- No individual connectors for Pichau, KaBuM, Amazon, or Terabyte; they may appear via Google Shopping. Specifications and variant identification require manual verification. External search does not have universal coverage. Tests and real credentials still require staging verification.

## Web Workspace and Dashboard

The frontend lives in `src/main/resources/static` and uses the real API. It does not store the Bearer token in JavaScript or `localStorage`. Session uses an `HttpOnly`, `SameSite=Strict` cookie with a 30-minute inactivity expiration and CSRF protection. Private login at `/login`, no open registration. The BCrypt hash must be configured locally; Bearer access remains separate and stateless.

- `GET /api/v1/dashboard`: persisted metrics, latest active monitors, and alerts.
- `GET /api/v1/session`: identity and CSRF token for the browser.
- The UI includes local/external search, manual offer confirmation, grouped monitors, favorites, per-offer chart and table history, notifications, and integration status.

See [local setup and verification](docs/LOCAL_SETUP.md). The UI was built without external JS dependencies, with an approved monochrome palette and fallback fonts; it is not a full reproduction of the prototype. It has not yet been tested in a browser with a running backend. There is no remote deployment.

### Local Finalization
- `GET /api/v1/monitors/details`: monitors with their products, in batch.
- `GET /api/v1/live/refresh/status` and `POST /api/v1/live/refresh`: status and manual refresh of eligible active links, using the same 24h window, 3-group limit, and scheduler lock.
- Per-offer chart with 7, 30, and 90-day periods or all available records, with no fabricated data.
- Login is rate-limited to 10 attempts in 5 minutes per instance (in-memory counter for personal use); does not replace edge protection for public deployment.

## Current Hosting

Chosen architecture: **Vercel (frontend), Northflank (backend), Neon (PostgreSQL)**. See [the Northflank guide](docs/NORTHFLANK_DEPLOY.md). Legacy Render files do not need to be used.
