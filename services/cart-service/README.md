# TechStore cart-service

Member 3's microservice in the TechStore split. It owns each user's
shopping cart. Extracted from the monolithic backend, so the API paths,
request/response shapes, validation and error messages are unchanged —
the frontend needs no changes for these endpoints.

Key idea: this service stores **only `productId` + `quantity`** per cart
item, keyed by the `userId` claim in the JWT. It has no user table and no
product table. Product names, prices and stock are read **live** from
product-service on every cart view/add/update, so a price or stock change
is reflected immediately (nothing stale is copied into the cart).

| Service | Port | Owner |
|---|---|---|
| user-service | 8081 | Member 1 |
| product-service | 8082 | Member 2 |
| **cart-service** | **8083** | **Member 3** |
| order-service | 8084 | Member 4 |

## Endpoints

Public API (same as monolith; all require `Authorization: Bearer <JWT>`
issued by user-service, verified here with the shared `JWT_SECRET` —
this service never reads the user database):

| Method | Path | Purpose |
|---|---|---|
| GET | `/api/v1/cart` | My cart (created empty on first use) |
| POST | `/api/v1/cart/items` | Add item `{productId, quantity}`; merges if already in cart |
| PUT | `/api/v1/cart/items/{productId}` | Set quantity `{quantity}`; `0` removes the item |
| DELETE | `/api/v1/cart/items/{productId}` | Remove one item, returns cart |
| DELETE | `/api/v1/cart` | Clear my cart (204) |
| GET | `/api/v1/health` | Public. Service + database status |

Response shape (unchanged): `CartResponse{id, items[{id, product,
quantity, lineTotal}], totalItems, subtotal, updatedAt}`, where `product`
is the full `ProductResponse` from product-service. Line totals use the
effective price: `discountPrice` when it is positive and below `price`
(the monolith rule), otherwise `price`.

Validation on add/update (unchanged from monolith): product must exist
and be active, otherwise `404 "Product not found."`; quantity (merged
total on add) must not exceed `stockQuantity`, otherwise
`422 "Only N unit(s) available for '<name>'."`. Removing an item that is
not in the cart is `404 "Item not found in cart."`. Errors use the shared
`ApiError` JSON shape; unauthenticated requests get 401, forbidden 403.

### If a carted product later disappears or is deactivated

The item is **excluded from the cart response and from
`totalItems`/`subtotal`**, but its stored row is **not deleted**. Reasons:
the user sees only what they can actually buy; if the product is
re-activated it reappears with its quantity intact; and the user can
still remove it explicitly (remove/quantity-0 never need a product
lookup). Checkout consistency is protected because order-service must
re-validate existence/active/stock/price against product-service at
checkout (see internal API) — a stale cart row can never become an order
for an unavailable product.

### Internal API (service-to-service only)

Guarded by header `X-Internal-Service-Key: ${INTERNAL_SERVICE_KEY}`
(missing/wrong key → 401 `ApiError`). Never expose these via the
frontend/Nginx public routes.

| Method | Path | Purpose |
|---|---|---|
| GET | `/internal/v1/carts/{userId}/items` | `{"userId":1,"items":[{"productId":2,"quantity":1}]}` — raw stored items (empty list if no cart). Order-service re-validates each item with product-service before creating an order. |
| DELETE | `/internal/v1/carts/{userId}/items` | Clear that user's cart after a successful order (204, also when no cart exists) |

### Calling product-service

`POST {PRODUCT_SERVICE_URL}/internal/v1/products/batch` with body
`{"productIds":[...]}` and the same `X-Internal-Service-Key` header,
using Spring `RestClient` (5s connect / 15s read timeout). It returns an
array of full `ProductResponse` objects (including `active`,
`stockQuantity`, `price`, `discountPrice`); unknown ids are absent.
If product-service is down/times out/errors, cart endpoints that need
product data return **503** with a clear `ApiError` message
("Product service is unavailable. Please try again later.") — no stack
trace. An empty cart needs no product call, so it still loads.

## Database

Own MySQL database, `techstore_carts` by default, tables `carts`
(`user_id` unique, plain column — no FK to user-service) and
`cart_items` (`cart_id` FK, `product_id` plain column — no FK to
product-service, unique per cart+product). No other service reads these
tables; order-service uses the internal API above.

## Environment variables

See `.env.example`:

| Variable | Default | Notes |
|---|---|---|
| `SERVER_PORT` | `8083` | |
| `DB_HOST` / `DB_PORT` | `localhost` / `3306` | MySQL host and port |
| `DB_NAME` | `techstore_carts` | Created automatically if missing |
| `DB_USERNAME` | — | `DB_USER` also accepted (monolith name) |
| `DB_PASSWORD` | — | Application database password, required by standalone Compose |
| `MYSQL_ROOT_PASSWORD` | — | Standalone MySQL only. Use a different password from `DB_PASSWORD` |
| `JWT_SECRET` | — | **Required.** Same secret as user-service, ≥32 chars |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173,http://127.0.0.1:5173` | Comma-separated |
| `PRODUCT_SERVICE_URL` | `http://product-service:8082` | Docker service name in the full stack; `http://localhost:8082` when running product-service on your host |
| `INTERNAL_SERVICE_KEY` | — | **Required.** Use the same random key in product-service and order-service |

## Run

Standalone with Docker (own MySQL on host port 3309; product-service
must be reachable at `PRODUCT_SERVICE_URL` — if it runs on your host
rather than in the same Docker network, set
`PRODUCT_SERVICE_URL=http://host.docker.internal:8082` in `.env`):

```bash
cp .env.example .env   # set both passwords, JWT_SECRET and INTERNAL_SERVICE_KEY
docker compose up --build
curl http://localhost:8083/api/v1/health
```

Use a non-root `DB_USERNAME`. MySQL applies these passwords when it first
initializes the data volume. For an existing volume, change the account
passwords in MySQL as well.

The `local-h2` profile provides development-only defaults for both keys.
Its default JWT secret matches user-service's `local-h2` profile. If you
override `JWT_SECRET`, use the signing secret configured in user-service.

With Maven (H2, no MySQL needed; product-service still needed for
non-empty carts):

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=local-h2
mvn test
```

## Viva notes

- **Why store only productId + quantity?** Prices/stock belong to
  product-service; copying them would go stale. One batch call per cart
  view avoids N+1 HTTP calls.
- **How is the user identified without a user table?** The JWT from
  user-service carries `userId`/`roles` claims and the email as subject;
  we verify the signature with the shared `JWT_SECRET` and trust the
  claims. Stateless, no session, no cross-service DB access.
- **What if product-service is down?** 503 `ApiError`, cart data is safe
  in our DB; the user retries. Internal raw-items/clear endpoints do not
  depend on product-service.
- **Database-per-service:** `techstore_carts` is ours alone; other
  services go through APIs, never our tables.
