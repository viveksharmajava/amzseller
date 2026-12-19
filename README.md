# amzseller

Spring Boot service that integrates **Amazon Selling Partner API (SP-API)** with Catalog Admin.

## Endpoints

| Method | Path | Description |
|--------|------|-------------|
| GET | `/amzseller/products` | List Amazon listed products (`searchListingsItems`) + pricing enrichment |
| GET | `/amzseller/marketplaces` | Seller marketplace participations |
| GET | `/amzseller/status` | Config / credential readiness |

`/amzseller/products`:

- Your Price from listings search `offers[]` (prefer `offerType=B2C` → `price.amount`)
- Competitive price via `GET /products/pricing/v0/competitivePrice` (`getCompetitivePricing`)

SP-API request/response bodies are logged at INFO under `com.playpro.amzseller.client`.

### Query params for `/amzseller/products`

- `pageSize` (1–20, default 20)
- `pageToken` — pagination token from previous response
- `sku` — filter by seller SKU
- `status` — e.g. `BUYABLE` or `DISCOVERABLE`

## Configuration

- **Local:** `src/main/resources/application.properties` (gitignored) holds your Amazon credentials for local runs.
- **Prod:** `application-prod.properties` has no credentials; pass them as env vars / `docker run -e`.

Required runtime env vars in production:

| Env var | Purpose |
|---------|---------|
| `AMAZON_CLIENT_ID` | LWA client id |
| `AMAZON_CLIENT_SECRET` | LWA client secret |
| `AMAZON_REFRESH_TOKEN` | SP-API refresh token |
| `AMAZON_SELLER_ID` | Merchant / Seller ID |
| `AMAZON_APPLICATION_ID` | SP-API application / solution id (optional but recommended) |

Optional: `AMAZON_SPAPI_ENDPOINT`, `AMAZON_MARKETPLACE_ID`, `CORS_ALLOWED_ORIGINS`, `SERVER_PORT`.

Until LWA credentials are set, the service returns **demo listings**.

Default port: **8089**.

## Run (local)

```bash
cd C:\vivek\project\amzseller
mvn spring-boot:run
```

## CI / Docker

Pushing to `main` runs `.github/workflows/deploy-backend.yml`, which builds the jar and pushes:

`asia-south1-docker.pkg.dev/project-e351ea0a-f825-4e53-b5f/ecommerce-apps/amzseller-service:latest`

Requires the repo secret `GCP_SA_KEY` (same as catalog / party).

Example production run (image already uses `SPRING_PROFILES_ACTIVE=prod`):

```bash
docker run -d --name amzseller -p 8089:8089 \
  -e AMAZON_CLIENT_ID=amzn1.application-oa2-client.... \
  -e AMAZON_CLIENT_SECRET=... \
  -e AMAZON_REFRESH_TOKEN=Atzr|... \
  -e AMAZON_SELLER_ID=A........ \
  -e AMAZON_APPLICATION_ID=amzn1.sp.solution.... \
  -e CORS_ALLOWED_ORIGINS=https://your-catalog-admin.example \
  asia-south1-docker.pkg.dev/project-e351ea0a-f825-4e53-b5f/ecommerce-apps/amzseller-service:latest
```

## Docs

- https://developer-docs.amazon.com/sp-api/docs/automate-your-sp-api-calls-using-java-sdk
- https://developer-docs.amazon.com/sp-api/reference/searchlistingsitems
