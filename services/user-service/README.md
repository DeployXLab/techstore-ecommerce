# TechStore user-service

Member 1's microservice in the TechStore split. It owns everything about
accounts: registration, login, profile and delivery addresses. It was
extracted from the monolithic backend, so the API paths, request/response
shapes, password hashing (BCrypt) and validation rules are unchanged —
the frontend needs no changes for these endpoints.

The service issues the JWT used across TechStore. The token subject is the
user's email and it carries two claims, `userId` and `roles`
(e.g. `ROLE_CUSTOMER`, `ROLE_ADMIN`), exactly as the monolith issued it.
Other services verify the token with the shared `JWT_SECRET`; they do not
need this service's database.

| Service | Port | Owner |
|---|---|---|
| **user-service** | **8081** | **Member 1** |
| product-service | 8082 | Member 2 |
| cart-service | 8083 | Member 3 |
| order-service | 8084 | Member 4 |

## Endpoints

| Method | Path | Auth | Purpose |
|---|---|---|---|
| POST | `/api/v1/auth/register` | public | Create account, returns token + user (201) |
| POST | `/api/v1/auth/login` | public | Log in, returns token + user |
| GET | `/api/v1/auth/me` | Bearer token | Current user's profile |
| PUT | `/api/v1/auth/me` | Bearer token | Update full name and phone |
| GET | `/api/v1/addresses` | Bearer token | List my addresses (default first) |
| POST | `/api/v1/addresses` | Bearer token | Add an address (201) |
| PUT | `/api/v1/addresses/{addressId}` | Bearer token | Update one of my addresses |
| DELETE | `/api/v1/addresses/{addressId}` | Bearer token | Delete one of my addresses (204) |
| GET | `/api/v1/health` | public | Service and database status |

## Database

This service owns its own MySQL database, `techstore_users` by default,
with tables `users`, `roles`, `user_roles` and `addresses`. No other
service reads these tables directly.

On startup (when `APP_SEED_ENABLED=true`, the default) it seeds the
`ROLE_CUSTOMER` and `ROLE_ADMIN` roles plus two demo accounts, the same
ones the monolith seeded:

- `customer@techstore.lk` / `demo1234`
- `admin@techstore.lk` / `demo1234`

Set `APP_SEED_ENABLED=false` for a real deployment.

## Environment variables

See `.env.example`. The important ones:

| Variable | Default | Notes |
|---|---|---|
| `SERVER_PORT` | `8081` | |
| `DB_HOST` / `DB_PORT` | `localhost` / `3306` | MySQL host and port |
| `DB_NAME` | `techstore_users` | Created automatically if missing |
| `DB_USERNAME` | — | `DB_USER` also accepted (monolith name) |
| `DB_PASSWORD` | — | |
| `JWT_SECRET` | — | **Required.** Same secret in every service, at least 32 characters |
| `JWT_EXPIRATION_MS` | `86400000` | Token lifetime (24 hours) |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173,...` | Comma-separated |
| `APP_SEED_ENABLED` | `true` | Seed roles + demo users |

## Build and run with Docker

From this directory (`services/user-service`):

```bash
docker build -t techstore-user-service .

docker run --rm -p 8081:8081 \
  -e DB_HOST=host.docker.internal \
  -e DB_NAME=techstore_users \
  -e DB_USERNAME=techstore_user \
  -e DB_PASSWORD=your-db-password \
  -e JWT_SECRET=your-long-random-secret-at-least-32-chars \
  techstore-user-service
```

`DB_HOST` must point at a MySQL server the container can reach. On
Windows/macOS `host.docker.internal` reaches MySQL on your machine; on
Linux use your machine's LAN IP or run MySQL in Docker on a shared
network. The container runs as a non-root user and has a healthcheck
against `/api/v1/health`.

Quick check once it is up:

```bash
curl http://localhost:8081/api/v1/health

curl -X POST http://localhost:8081/api/v1/auth/register \
  -H "Content-Type: application/json" \
  -d '{"fullName":"Test User","email":"test@example.com","phone":"+94770000000","password":"secret123"}'
```

## Run and test with Maven (no MySQL needed)

The `local-h2` profile runs against an in-memory H2 database:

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
