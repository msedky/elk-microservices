# ELK Stack Microservices

Two Spring Boot microservices backed by PostgreSQL + Elasticsearch, with Logstash log shipping and Kibana dashboards.

## Architecture

```
Client
  ├── POST/GET/PUT/DELETE  ──▶  product-service :8080  ──▶  PostgreSQL :5432
  └── GET /search          ──▶  product-service :8080  ──▶  Elasticsearch :9200
                                                              ▲
sync-service :8081  ──── reads un-synced rows ──▶  PostgreSQL
sync-service :8081  ──── bulk indexes ──────────▶  Elasticsearch

Both services  ──── JSON logs ──▶  Logstash :5000  ──▶  Elasticsearch
                                                          ▲
Kibana :5601  ──────────────────────────────────────────-╯
```

## Project Structure

```
elk-microservices/
├── docker-compose.yml
├── elk-microservices_postman_collection.json   ← Postman collection
├── logstash/pipeline/logstash.conf
├── product-service/
└── sync-service/
```

## Quick Start

```bash
docker compose up --build
```

Services come up in order (postgres → elasticsearch → logstash/kibana → microservices).

## Postman Collection

A ready-to-use Postman collection is included at the root of the project:

```
elk-microservices_postman_collection.json
```

Import it into Postman via **File → Import**, then run the requests in this order:

1. `createProduct` — inserts a product into PostgreSQL
2. `getAllProducts` — verifies the product was saved
3. `sync-trigger` — syncs today's records into Elasticsearch (date defaults to today)
4. `searchByKeyword` — searches Elasticsearch by keyword (e.g. `wireless`)

## API Reference

### product-service (port 8080)

| Method | Path | Description |
|--------|------|-------------|
| POST | /api/v1/products | Create a product |
| GET | /api/v1/products | List all products |
| GET | /api/v1/products/{id} | Get by ID |
| PUT | /api/v1/products/{id} | Update |
| DELETE | /api/v1/products/{id} | Delete (also removes from ES) |
| GET | /api/v1/products/search?keyword=... | Full-text search via Elasticsearch |

**Example — create product:**
```bash
curl -X POST http://localhost:8080/api/v1/products \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Wireless Headphones",
    "description": "Noise-cancelling over-ear headphones with 30h battery",
    "category": "Electronics",
    "price": 149.99,
    "stock": 50
  }'
```

**Example — search:**
```bash
curl "http://localhost:8080/api/v1/products/search?keyword=wireless"
```

### sync-service (port 8081)

| Method | Path | Description |
|--------|------|-------------|
| POST | /api/v1/sync/trigger | Manually trigger sync (defaults to yesterday) |
| POST | /api/v1/sync/trigger?date=2026-05-25 | Sync a specific date |

**Automatic cron:** Every day at midnight (`0 0 0 * * *`).  
Override via env: `SYNC_CRON="0 */5 * * * *"` (every 5 minutes for dev/test).

## How the Sync Works

1. `sync-service` wakes at midnight via `@Scheduled`
2. Queries PostgreSQL for rows where `synced_to_es = false` AND `created_at` falls within yesterday
3. Converts each `Product` → `ProductDocument` and bulk-saves to Elasticsearch
4. Marks those rows `synced_to_es = true` in the same transaction
5. Processes in configurable batches (default 500) to handle large datasets safely

## Kibana

Open http://localhost:5601 → **Discover** → create index pattern `products` and `app-logs-*`.

## Environment Variables

| Variable | Default | Notes |
|----------|---------|-------|
| SPRING_DATASOURCE_URL | jdbc:postgresql://localhost:5432/productsdb | |
| SPRING_DATASOURCE_USERNAME | postgres | |
| SPRING_DATASOURCE_PASSWORD | postgres | |
| ELASTICSEARCH_URIS | http://localhost:9200 | |
| SYNC_CRON | 0 0 0 * * * | Cron for sync-service |
| SYNC_BATCH_SIZE | 500 | Rows per batch |
