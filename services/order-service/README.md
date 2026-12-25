# TechStore order-service

Member 4's microservice in the TechStore split. It owns checkout,
customer orders, admin order management and the admin dashboard. It
was extracted from the monolithic backend, so the API paths,
request/response shapes and order rules are unchanged — the frontend
needs no changes for these endpoints.

| Service | Port | Owner |
|---|---|---|
| user-service | 8081 | Member 1 |
| product-service | 8082 | Member 2 |
| cart-service | 8083 | Member 3 |
| **order-service** | **8084** | **Member 4** |

## Endpoints

| Method | Path | Auth | Purpose |
|---|---|---|---|
| POST | `/api/v1/orders` | Bearer token | Checkout (201) |
| GET | `/api/v1/orders` | Bearer token | My orders, newest first |
| GET | `/api/v1/orders/id/{id}` | Bearer token | One order by id (owner or admin) |
| GET | `/api/v1/orders/{orderNumber}` | Bearer token | One order by number (owner or admin) |
| PATCH | `/api/v1/orders/{orderNumber}/cancel` | Bearer token | Cancel my PENDING order |
| GET | `/api/v1/admin/orders` | `ROLE_ADMIN` | All orders, newest first |
| PATCH | `/api/v1/admin/orders/{orderNumber}/status` | `ROLE_ADMIN` | Change an order's status |
| GET | `/api/v1/admin/dashboard` | `ROLE_ADMIN` | Revenue/order stats + product stats |
| GET | `/api/v1/health` | public | Service and database status |

## How identity works (no user database)

This service verifies the JWT issued by user-service with the shared
`JWT_SECRET` and builds the caller **only from token claims**:
subject = email, `userId`, `roles`, and an optional `name`/`fullName`
claim if one is ever added. There is no users table and no lookup in
user-service, so a customer who has just registered (and exists only
in user-service's database) can check out immediately.

Each order stores snapshots taken at checkout: `userId`,
`customerName` (name claim, falling back to the checkout shipping
name because current tokens carry no name claim) and `customerEmail`
(token subject). Order items likewise store `productId` plus
slug/name/sku/image/unit-price snapshots. There are no foreign keys
to user or product tables.

## Checkout flow

1. Items come from the request body when `items` is present and
   non-empty; otherwise the cart is fetched from cart-service
   (`GET /internal/v1/carts/{userId}/items`). An empty cart is a 400,
   as in the monolith.
2. Stock is reserved via product-service
   (`POST /internal/v1/products/reserve`), which returns the
   name/sku/slug/image/price snapshots stored on the order. If
   reserving fails (e.g. insufficient stock), no order is created.
3. The order is saved with the monolith's rules: status `PENDING`,
   `CARD` payments start `PAID` (others `PENDING`), shipping is free
   for `PICKUP` or a subtotal of 50,000+, otherwise a flat 750, and
   order numbers look like `TS-2026-1234`. If saving fails after the
   reserve, the stock is restored
   (`POST /internal/v1/products/restore`).
4. The cart is cleared (`DELETE /internal/v1/carts/{userId}/items`)
   after every successful checkout — even when items were sent
   explicitly, matching the monolith. If clearing fails, checkout
   still succeeds and the failure is logged; the order already
   exists, and a stale cart is harmless compared with failing a paid
   checkout.

All internal calls send `X-Internal-Service-Key`
(`INTERNAL_SERVICE_KEY`, default `local-dev-only-change-me` for local
development only — set the same real value in every service
elsewhere).

Cancellation restores stock through product-service before marking
the order `CANCELLED` (customers may cancel only `PENDING` orders;
a `PAID` payment becomes `REFUNDED`), so if product-service is down
the order stays `PENDING` and the cancel can be retried. Admin
status changes keep the monolith's behaviour: any transition is
accepted, moving to `CANCELLED` restores stock and refunds, moving
to `DELIVERED` marks the payment `PAID`.

The dashboard combines this service's order figures (revenue from
non-cancelled orders, total/pending counts, 6 most recent orders)
with product figures from
`GET /internal/v1/products/stats`. Downstream business errors
(400/404/409, e.g. insufficient stock) keep their status and
message; an unreachable or erroring downstream service returns a
502 `ApiError` with a plain message, never a stack trace.

Known saga limitation: there is no distributed transaction across
services. If the process dies between reserving stock and saving the
order (or between restoring stock and saving a cancellation), stock
and orders can drift and need manual reconciliation. The
compensating calls above cover ordinary failures.

## Database

This service owns its own MySQL database, `techstore_orders` by
default, with tables `orders` and `order_items`. No other service
reads these tables directly.

## Environment variables

See `.env.example`. The important ones:

| Variable | Default | Notes |
|---|---|---|
| `SERVER_PORT` | `8084` | |
| `DB_HOST` / `DB_PORT` | `localhost` / `3306` | MySQL host and port |
| `DB_NAME` | `techstore_orders` | Created automatically if missing |
| `DB_USERNAME` | — | `DB_USER` also accepted (monolith name) |
| `DB_PASSWORD` | — | |
| `JWT_SECRET` | — | **Required.** Same secret as user-service, at least 32 characters |
| `JWT_EXPIRATION_MS` | `86400000` | Only used by the test token helper |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173,...` | Comma-separated |
| `PRODUCT_SERVICE_URL` | `http://product-service:8082` | Internal product API |
| `CART_SERVICE_URL` | `http://cart-service:8083` | Internal cart API |
| `INTERNAL_SERVICE_KEY` | `local-dev-only-change-me` | Sent as `X-Internal-Service-Key`; change outside local dev |

## Build and run with Docker

Standalone, with its own MySQL (host port 3310):

```bash
cp .env.example .env   # edit JWT_SECRET etc.
docker compose up --build
curl http://localhost:8084/api/v1/health
```

The Compose file does not include product/cart services; by default
it reaches them on your computer via `host.docker.internal:8082/8083`
(override with `PRODUCT_SERVICE_URL` / `CART_SERVICE_URL`). Checkout
and the dashboard need them; health and order reads do not.

Or build and run just the app image against your own MySQL:

```bash
docker build -t techstore-order-service .

docker run --rm -p 8084:8084 \
  -e DB_HOST=host.docker.internal \
  -e DB_NAME=techstore_orders \
  -e DB_USERNAME=techstore_user \
  -e DB_PASSWORD=your-password \
  -e JWT_SECRET=your-shared-secret-at-least-32-chars \
  -e PRODUCT_SERVICE_URL=http://host.docker.internal:8082 \
  -e CART_SERVICE_URL=http://host.docker.internal:8083 \
  techstore-order-service
```

The container runs as a non-root user and has a healthcheck against
`/api/v1/health`.

## Run and test with Maven (no MySQL needed)

The `local-h2` profile runs against an in-memory H2 database
(product/cart URLs point at localhost:8082/8083):

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=local-h2
```

Run the tests (also H2-backed, via the `test` profile; downstream
clients are mocked):

```bash
mvn test
```

To run against MySQL instead, set the environment variables above and
start without the profile:

```bash
mvn spring-boot:run
```
