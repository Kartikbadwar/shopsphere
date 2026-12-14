# E-Commerce Backend API

Monolithic e-commerce backend built with **Java 21, Spring Boot 4.1, Spring Security (JWT), Spring Data JPA, MySQL, Flyway, Redis, Docker**.

## Features
- JWT authentication (access token + rotating refresh token), BCrypt passwords, roles: `ADMIN`, `SELLER`, `CUSTOMER`
- Products: create / update / soft-delete, search by name, filter by category and price range, sorting, pagination
- Redis caching of product details and search results (evicted on any product or stock change)
- Cart: add, update quantity, remove, clear (stock is validated)
- Checkout: converts cart to order and reserves stock in **one transaction**
- **Overselling prevention:** atomic SQL `UPDATE ... SET stock = stock - ? WHERE stock >= ?`
- Simulated payment with **idempotency keys** (retries never charge twice) and row locking
- **Auto-cancel** unpaid orders after 5 minutes (scheduled job) and restore stock
- Product images, shipping address at checkout, product reviews and ratings
- Admin: dashboard stats, list orders, move orders CONFIRMED -> SHIPPED -> DELIVERED, enable/disable users
- Global exception handling (RFC 7807 `ProblemDetail`), bean validation, Swagger UI, Actuator
- Unit tests (JUnit 5 + Mockito), JaCoCo coverage, Dockerfile, docker-compose, GitHub Actions CI

## Architecture
```
controller  ->  service  ->  repository  ->  MySQL
                   |
                   +-> Redis (cache)         security: JwtAuthFilter -> SecurityConfig
scheduler (order expiry)                     exception: GlobalExceptionHandler
```

## Run it

### Option A: Docker (easiest)
```bash
docker compose up --build
```
### Option B: Local MySQL and Redis
Start MySQL and Redis, then:
```bash
mvn spring-boot:run
```
Defaults: MySQL `root/root` on `localhost:3306`, Redis `localhost:6379`. Override with env vars `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `REDIS_HOST`, `JWT_SECRET` (Base64, 32+ bytes).

- Swagger UI: http://localhost:8080/swagger-ui.html
- Default admin: `admin@shop.com` / `Admin@12345` (change via `ADMIN_EMAIL`, `ADMIN_PASSWORD`). Demo customer: `customer@shop.com` / `Customer@123`

## Database migrations (Flyway)
The schema is managed by **Flyway**, not Hibernate (`ddl-auto: none`). Migrations live in
`src/main/resources/db/migration/mysql`.

- On startup Flyway applies any new `V<n>__description.sql` files and records them in the `flyway_schema_history` table.
- To change the schema: add a **new** file (e.g. `V2__add_product_sku.sql`) to that folder. Never edit a migration that has already run (Flyway checksums will fail).
- Databases created before Flyway existed are baselined at version 1 automatically (`baseline-on-migrate`), so no data is lost.
- Set `spring.jpa.hibernate.ddl-auto=validate` to make the app fail on startup if an entity and the migrations disagree.

## API summary
| Method | Path | Access |
|---|---|---|
| POST | `/api/auth/register`, `/login`, `/refresh`, `/logout` | public |
| GET | `/api/products`, `/api/products/{id}`, `/api/categories` | public |
| POST/PUT/DELETE | `/api/products[/{id}]` | ADMIN, SELLER (own products) |
| GET | `/api/seller/products` | ADMIN, SELLER |
| POST/DELETE | `/api/categories[/{id}]` | ADMIN |
| GET/POST/PUT/DELETE | `/api/cart`, `/api/cart/items[/{productId}]` | logged in |
| GET | `/api/products/{id}/reviews` | public |
| POST | `/api/products/{id}/reviews` (create or update my review) | logged in |
| POST | `/api/orders` (checkout; body = shipping address: fullName, phone, addressLine, city, state, pincode) | logged in |
| GET | `/api/orders`, `/api/orders/{id}` | owner / ADMIN |
| POST | `/api/orders/{id}/pay`, `/api/orders/{id}/cancel` | owner |
| GET | `/api/admin/orders`, `/api/admin/users`, `/api/admin/stats` | ADMIN |
| PATCH | `/api/admin/orders/{id}/status?status=SHIPPED`, `/api/admin/users/{id}/enabled?value=false` | ADMIN |

Search example: `GET /api/products?q=phone&categoryId=1&minPrice=100&maxPrice=900&sortBy=price&direction=asc&page=0&size=20`

Payment example: `POST /api/orders/5/pay` with `{"method":"CARD","idempotencyKey":"abc-123"}` (add `"simulateFailure": true` to test a declined payment).

## Performance and testing (fill in YOUR real numbers, with screenshots)

### 1. Seed data
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=seed -Dspring-boot.run.arguments=--app.seed.count=50000
```
### 2. Redis speed-up (JMeter or Postman Runner)
1. Stop Redis (or set `spring.cache.type=none`) and send 100 requests to `GET /api/products?q=phone&page=0&size=20`. Note the average ms.
2. Start Redis, send the same 100 requests. Note the average ms.
3. `% faster = (old - new) / old * 100`
### 3. Concurrency / overselling proof
1. Create a product with `stock = 100`.
2. In JMeter, 1000 users each add 1 unit to their own cart and POST `/api/orders`.
3. Verify in the DB: successful orders = 100, `stock = 0`, never negative.
### 4. Test coverage
```bash
mvn verify          # report: target/site/jacoco/index.html
```
| Metric | My result | Evidence |
|---|---|---|
| Listing response time without cache | | |
| Listing response time with Redis | | |
| Orders accepted for 100 units of stock | | |
| Test count / coverage | | |
| Number of REST endpoints (Swagger) | | |

## Added in the second round

| Method | Path | Who |
|---|---|---|
| GET / PUT / DELETE | `/api/wishlist`, `/api/wishlist/{productId}` | logged in |
| POST | `/api/coupons/validate` (preview a code on my cart) | logged in |
| GET / POST | `/api/admin/coupons` | ADMIN |
| PATCH | `/api/admin/coupons/{id}/active?value=` | ADMIN |
| POST | `/api/seller/uploads` (multipart field `file`, returns `{url}`) | ADMIN, SELLER |
| GET | `/uploads/**` (serves uploaded images) | public |
| GET / PUT | `/api/me` (profile, change name) | logged in |
| POST | `/api/me/password` (returns new tokens, signs out other devices) | logged in |

Checkout (`POST /api/orders`) accepts an optional `couponCode`. The order stores `couponCode` and `discountAmount`, and `totalAmount` is the amount after the discount.

Settings: `UPLOAD_DIR` (default `./uploads`). Uploads are limited to 5 MB and to JPG / PNG / GIF / WebP, checked by the file's real bytes.

Run the tests with `mvn test`. Test classes: `OrderServiceTest`, `PaymentServiceTest`, `ProductServiceTest`, `CouponServiceTest`, `ReviewServiceTest`, `WishlistServiceTest`, `StatsServiceTest`, `AccountServiceTest`, `StorageServiceTest`, `JwtServiceTest`.
