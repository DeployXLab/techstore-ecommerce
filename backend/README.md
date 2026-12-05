# TechStore Backend API

Spring Boot 3.4 (Java 21) REST API for the TechStore technology e-commerce platform, backed by MySQL and secured with Stateless JWT authentication and role-based access control (`ROLE_CUSTOMER`, `ROLE_ADMIN`).

## Package Architecture

```text
com.techstore.api
├── config/       # SecurityConfig, CORS, DataSeeder
├── controller/   # REST controllers (Health, Auth, Categories, Products, Cart, Orders, Addresses, Admin)
├── dto/          # Validated request records & response DTOs
├── entity/       # 10 JPA entities (User, Role, Category, Product, ProductImage, Cart, CartItem, Order, OrderItem, Address)
├── exception/    # GlobalExceptionHandler & custom exceptions
├── repository/   # Spring Data JPA repositories & ProductSpecification
├── security/     # JwtService, JwtAuthenticationFilter, UserPrincipal, CustomUserDetailsService
└── service/      # Service interfaces & @Transactional implementations
```

---

## Running Locally

### Prerequisites
- **Java 21** (JDK 21+)
- **Maven 3.9+**
- **MySQL 8.x** running locally (or in Docker)

### 1. Create MySQL User & Database (Optional if using root)
`application.yml` uses `createDatabaseIfNotExist=true` on `DB_NAME` (default `techstore_db`), or you can create it manually:

```sql
CREATE DATABASE IF NOT EXISTS techstore_db;
CREATE USER IF NOT EXISTS 'techstore_user'@'localhost' IDENTIFIED BY 'your_strong_password';
GRANT ALL PRIVILEGES ON techstore_db.* TO 'techstore_user'@'localhost';
FLUSH PRIVILEGES;
```

### 2. Set Required Environment Variables
Copy `.env.example` or export variables in your shell (passwords and JWT secrets are never hardcoded):

```bash
export DB_HOST=localhost
export DB_PORT=3306
export DB_NAME=techstore_db
export DB_USER=techstore_user
export DB_PASSWORD=your_strong_password
export JWT_SECRET=replace-with-at-least-64-characters-random-secret-key-for-hs256-signing
export CORS_ALLOWED_ORIGINS=http://localhost:5173
```

### 3. Build, Test, and Run

```bash
cd backend
mvn test
mvn spring-boot:run
```

The API starts on `http://localhost:8080`.
Seed data (`APP_SEED_ENABLED=true` by default) initializes `ROLE_CUSTOMER`, `ROLE_ADMIN`, 7 product categories, sample products, and demo accounts:
- Customer: `customer@techstore.lk` / `demo1234`
- Admin: `admin@techstore.lk` / `demo1234`

---

## REST API Documentation

Base URL: `http://localhost:8080/api/v1`

For protected endpoints, pass header:
`Authorization: Bearer <jwt_token>`

### 1. Health Check
| Method | Endpoint | Auth | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/health` | Public | Returns service & database status (`UP` / `DOWN`) |

### 2. Authentication & Profile
| Method | Endpoint | Auth | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/auth/register` | Public | Register a new `CUSTOMER` account, returns `{ token, user }` |
| `POST` | `/auth/login` | Public | Authenticate email & password, returns `{ token, user }` |
| `GET` | `/auth/me` | Authenticated | Get logged-in user's profile |
| `PUT` | `/auth/me` | Authenticated | Update logged-in user's `fullName` and `phone` |

**Example `POST /auth/register` payload:**
```json
{
  "fullName": "Kasun Perera",
  "email": "kasun@example.lk",
  "phone": "+94 77 123 4567",
  "password": "password123"
}
```

### 3. Categories (Public)
| Method | Endpoint | Auth | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/categories` | Public | List active categories with active product counts |

### 4. Products (Public)
| Method | Endpoint | Auth | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/products` | Public | Filter/search/sort products (`q`, `category`, `brand`, `minPrice`, `maxPrice`, `inStockOnly`, `specialOfferOnly`, `sort`) |
| `GET` | `/products/search?q=macbook` | Public | Search products by keyword |
| `GET` | `/products/category/{slug}` | Public | List products in category slug |
| `GET` | `/products/{id}` | Public | Get product details by numeric ID |
| `GET` | `/products/slug/{slug}` | Public | Get product details by slug |

`sort` options: `featured`, `price-asc`, `price-desc`, `newest`, `discount`.

### 5. Shopping Cart (Authenticated)
| Method | Endpoint | Auth | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/cart` | Authenticated | Retrieve current user's shopping cart & subtotal |
| `POST` | `/cart/items` | Authenticated | Add product (`{ "productId": 1, "quantity": 2 }`) |
| `PUT` | `/cart/items/{productId}` | Authenticated | Update quantity (`{ "quantity": 3 }`; `0` removes item) |
| `DELETE` | `/cart/items/{productId}` | Authenticated | Remove a product from cart |
| `DELETE` | `/cart` | Authenticated | Clear entire cart |

### 6. Customer Addresses (Authenticated)
| Method | Endpoint | Auth | Description |
| :--- | :--- | :--- | :--- |
| `GET` | `/addresses` | Authenticated | List saved shipping addresses |
| `POST` | `/addresses` | Authenticated | Add a shipping address |
| `PUT` | `/addresses/{addressId}` | Authenticated | Update own address |
| `DELETE` | `/addresses/{addressId}` | Authenticated | Delete own address |

### 7. Orders (Authenticated Customer / Admin)
| Method | Endpoint | Auth | Description |
| :--- | :--- | :--- | :--- |
| `POST` | `/orders` | Authenticated | Place order (from `items` array or persisted cart), deducts stock atomically |
| `GET` | `/orders` | Authenticated | List logged-in customer's orders |
| `GET` | `/orders/{orderNumber}` | Owner or Admin | Get order details by order number (`TS-2026-XXXX`) |
| `GET` | `/orders/id/{id}` | Owner or Admin | Get order details by numeric ID |
| `PATCH` | `/orders/{orderNumber}/cancel` | Owner or Admin | Cancel `PENDING` order and restore product stock |

**Example `POST /orders` payload:**
```json
{
  "shippingName": "Kasun Perera",
  "shippingPhone": "+94 77 123 4567",
  "shippingAddress": "42 Galle Road, Colombo 03",
  "shippingCity": "Colombo",
  "shippingPostalCode": "00300",
  "deliveryType": "DELIVERY",
  "paymentMethod": "COD",
  "notes": "Call upon arrival",
  "items": [{ "productId": 1, "quantity": 1 }]
}
```
*(If `items` is omitted or empty, items are taken from the user's server-side shopping cart.)*

### 8. Admin Management (`ROLE_ADMIN` Required)
| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/admin/dashboard` | Revenue, order counts, low-stock alerts, recent orders |
| `GET` | `/admin/products` | List all products (active and inactive) |
| `POST` | `/admin/products` | Create a new product |
| `PUT` | `/admin/products/{id}` | Update product details |
| `DELETE` | `/admin/products/{id}` | Deactivate/soft-delete product |
| `PATCH` | `/admin/inventory/{productId}` | Update product `stockQuantity` |
| `GET` | `/admin/categories` | List all categories |
| `POST` | `/admin/categories` | Create a category |
| `PUT` | `/admin/categories/{id}` | Update a category |
| `DELETE` | `/admin/categories/{id}` | Delete category (if no active products assigned) |
| `GET` | `/admin/orders` | View all customer orders |
| `PATCH` | `/admin/orders/{orderNumber}/status` | Update order status (`PENDING`, `CONFIRMED`, `PROCESSING`, `SHIPPED`, `DELIVERED`, `CANCELLED`) |
