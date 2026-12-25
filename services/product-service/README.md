# TechStore product-service

Member 2's microservice in the TechStore split. It owns the catalogue:
categories, products, product images and specifications, plus admin
product/category/inventory management. It was extracted from the
monolithic backend, so the API paths, query parameters, filters, sort
options, request/response shapes and validation rules are unchanged —
the frontend needs no changes for these endpoints.

This service does **not** issue tokens and has no user tables. It
verifies the JWT issued by user-service (subject = email, claims
`userId` and `roles`, e.g. `ROLE_CUSTOMER`, `ROLE_ADMIN`) using the
shared `JWT_SECRET`, and builds the caller from those claims alone.
Public catalogue GETs need no token; `/api/v1/admin/**` requires
`ROLE_ADMIN` (401 without a valid token, 403 for a non-admin token).

| Service | Port | Owner |
|---|---|---|
| user-service | 8081 | Member 1 |
| **product-service** | **8082** | **Member 2** |
| cart-service | 8083 | Member 3 |
| order-service | 8084 | Member 4 |

## Endpoints

### Public (no auth)

| Method | Path | Purpose |
|---|---|---|
| GET | `/api/v1/products` | List active products. Params: `q`, `category` (slug), `brand`, `minPrice`, `maxPrice`, `inStockOnly`, `specialOfferOnly`, `sort` (`featured` default, `price-asc`, `price-desc`, `newest`, `discount`) |
| GET | `/api/v1/products/brands` | Distinct brands of active products |
| GET | `/api/v1/products/search?q=...` | Search active products |
| GET | `/api/v1/products/category/{slug}` | Active products in a category |
| GET | `/api/v1/products/{id}` | One active product by id |
| GET | `/api/v1/products/slug/{slug}` | One active product by slug |
| GET | `/api/v1/categories` | Active categories with active-product counts |
| GET | `/api/v1/health` | Service (`techstore-product-service`) and database status |

### Admin (`Authorization: Bearer <JWT>` with `ROLE_ADMIN`)

| Method | Path | Purpose |
|---|---|---|
| GET | `/api/v1/admin/products` | All products incl. inactive, newest first |
| POST | `/api/v1/admin/products` | Create product (201) |
| PUT | `/api/v1/admin/products/{id}` | Update product |
| DELETE | `/api/v1/admin/products/{id}` | Deactivate product (soft delete, 204) |
| PATCH | `/api/v1/admin/inventory/{productId}` | Set stock quantity |
| GET | `/api/v1/admin/categories` | All categories incl. inactive |
| POST | `/api/v1/admin/categories` | Create category (201) |
| PUT | `/api/v1/admin/categories/{id}` | Update category |
| DELETE | `/api/v1/admin/categories/{id}` | Delete category (204; blocked while it has active products) |

### Internal (service-to-service only)

Every internal request must send header
`X-Internal-Service-Key: <INTERNAL_SERVICE_KEY>`. A missing or wrong
key returns 401. These endpoints are for cart-service and
order-service only — never call them from the browser and never route
`/internal/**` through the public Nginx/frontend.

> **Warning:** if `INTERNAL_SERVICE_KEY` is not set, the service falls
> back to `local-dev-only-change-me` so local development works out of
> the box. That default is public knowledge — set a real, shared
> `INTERNAL_SERVICE_KEY` (identical in product/cart/order services) in
> every real deployment, including AWS.

| Method | Path | Purpose |
|---|---|---|
| POST | `/internal/v1/products/batch` | Body `{"productIds":[1,2]}` → JSON array of full `ProductResponse` for found products, in requested order, inactive included (`active` flag present), missing ids omitted |
| POST | `/internal/v1/products/reserve` | Body `{"items":[{"productId":1,"quantity":2}]}` → `{"items":[{"productId":1,"slug":"...","name":"...","sku":"...","imageUrl":"...","unitPrice":123.00,"quantity":2,"lineTotal":246.00}]}`. Atomic all-or-nothing stock decrement with row locks; duplicate productIds are aggregated; unit price is `discountPrice` if set, else `price`. Missing/inactive product → 404; insufficient stock → 422 (monolith message) |
| POST | `/internal/v1/products/restore` | Same items body → 204. Increments stock back (e.g. cancelled order). Missing products are ignored so cancellation never fails on a removed product; inactive products are still restored |
| GET | `/internal/v1/products/stats` | `{"totalProducts":n,"lowStockCount":n,"outOfStockCount":n,"lowStockProducts":[...]}` using the monolith dashboard definitions: all products incl. inactive; low stock = `0 < stock <= lowStockThreshold`; out of stock = `stock == 0`; `lowStockProducts` = `stock <= lowStockThreshold` (includes out-of-stock), sorted by stock ascending |

## Database

This service owns its own MySQL database, `techstore_products` by
default, with tables `categories`, `products`, `product_images` and
`product_specifications`. No other service reads these tables
directly; cart/order services use the internal API above.

On startup (when `APP_SEED_ENABLED=true`, the default) it seeds
exactly the monolith's catalogue: 7 categories and 15 products with
their images and specifications. Seeding is idempotent — categories
are matched by slug and products by SKU — so restarts never duplicate
rows or overwrite admin edits. Set `APP_SEED_ENABLED=false` for a
real deployment.

## Environment variables

See `.env.example`. The important ones:

| Variable | Default | Notes |
|---|---|---|
| `SERVER_PORT` | `8082` | |
| `DB_HOST` / `DB_PORT` | `localhost` / `3306` | MySQL host and port |
| `DB_NAME` | `techstore_products` | Created automatically if missing |
| `DB_USERNAME` | — | `DB_USER` also accepted (monolith name) |
| `DB_PASSWORD` | — | |
| `DB_USE_SSL` | `false` | Set `true` for RDS with SSL |
| `JWT_SECRET` | — | **Required.** Same secret in every service, at least 32 characters |
| `INTERNAL_SERVICE_KEY` | `local-dev-only-change-me` | **Change in real deployments.** Same value in product/cart/order services |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173,http://127.0.0.1:5173` | Comma-separated |
| `APP_SEED_ENABLED` | `true` | Seed the catalogue |

## Run standalone with Docker Compose (own MySQL)

From this directory (`services/product-service`), copy `.env.example`
to `.env`, fill in real local values, then:

```bash
docker compose up --build
```

This starts MySQL (host port **3308**, so it does not clash with
user-service's 3307) and product-service on
<http://localhost:8082>. `DB_HOST`/`DB_PORT` in `.env` are overridden
inside Compose so the app talks to that MySQL container; the database
is `techstore_products` from `DB_NAME`.

Quick check once it is up:

```bash
curl http://localhost:8082/api/v1/health
curl "http://localhost:8082/api/v1/products?sort=price-asc"
curl -X POST http://localhost:8082/internal/v1/products/batch \
  -H "Content-Type: application/json" \
  -H "X-Internal-Service-Key: $INTERNAL_SERVICE_KEY" \
  -d '{"productIds":[1,2]}'
```

Stop with Ctrl+C, then `docker compose down` (add `-v` to delete the
local database data too).

## Run in the root Compose stack

In the full stack, the root `docker-compose.yml` builds this service
from `services/product-service`, runs it on port 8082 next to the
other services, and the frontend Nginx routes `/api/v1/products*`,
`/api/v1/categories` and the product/category/inventory parts of
`/api/v1/admin/**` to it. The root stack must pass the same
`JWT_SECRET` and `INTERNAL_SERVICE_KEY` to every service, and give
this service its own database (`techstore_products`) — on AWS that is
an RDS MySQL schema/endpoint via `DB_HOST`, not the local Compose
MySQL container. `/internal/**` stays unrouted publicly; cart/order
containers reach it directly at `http://product-service:8082`.

## Build and run with Docker only

```bash
docker build -t techstore-product-service .

docker run --rm -p 8082:8082 \
  -e DB_HOST=host.docker.internal \
  -e DB_NAME=techstore_products \
  -e DB_USERNAME=techstore_user \
  -e DB_PASSWORD=<your-local-password> \
  -e JWT_SECRET=<shared-secret-at-least-32-chars> \
  -e INTERNAL_SERVICE_KEY=<shared-internal-key> \
  techstore-product-service
```

`DB_HOST` must point at a MySQL server the container can reach. The
container runs as a non-root user and has a healthcheck against
`/api/v1/health`.

## Run and test with Maven (no MySQL needed)

The `local-h2` profile runs against an in-memory H2 database and
seeds the catalogue:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=local-h2
```

Run the tests (also H2-backed, via the `test` profile):

```bash
mvn test
```

To run against MySQL instead, set the environment variables above and
start without the profile:

```bash
mvn spring-boot:run
```

## Viva points

- **Database per service:** product-service owns `techstore_products`
  (categories/products/images/specifications). Other services never
  join its tables; they call the internal API. That is what lets each
  service be deployed and scaled independently.
- **Why reserve/restore exist:** checkout used to lock product rows
  and decrement stock inside one monolith transaction. Across
  services that becomes an explicit API: order-service calls
  `reserve` (atomic, row-locked, all-or-nothing, returns the price/
  name/sku/image snapshot stored on the order item) and calls
  `restore` if the order is cancelled. Duplicate items are aggregated
  so stock is checked once per product.
- **Auth without a user DB:** user-service issues the JWT;
  product-service only verifies signature + expiry with the shared
  `JWT_SECRET` and reads `userId`/`roles` claims. Admin endpoints
  require `ROLE_ADMIN`; catalogue GETs are public, as in the monolith.
- **Internal key:** service-to-service calls carry
  `X-Internal-Service-Key` instead of a user token, because there is
  no logged-in user behind a stock reservation. The local-dev default
  must be replaced in real deployments, and `/internal/**` must not
  be exposed through the public Nginx.
- **Same API as the monolith:** paths, filters (`q`, `category`,
  `brand`, price range, `inStockOnly`, `specialOfferOnly`), sorts and
  DTO shapes were copied, not redesigned, so the frontend is
  unchanged. Product delete is a soft delete (`active=false`), and
  the seed data is byte-for-byte the monolith's 7 categories /
  15 products, seeded idempotently by slug/SKU.
- **Stats definitions** match the old admin dashboard exactly,
  including counting inactive products and listing out-of-stock
  products inside `lowStockProducts`.
