# ShopSphere: Full-Stack E-Commerce (Spring Boot + React)

A complete online store: browse products with photos, search and filter, cart, checkout with delivery address,
simulated payment, order tracking, product reviews, and an admin/seller panel.

```
fullstack-ecommerce/
  backend/    Spring Boot 4, Java 21, Spring Security + JWT, JPA, MySQL, Flyway, Redis   (see backend/README.md)
  frontend/   React 19 + Vite + React Router + Axios (no UI library, all CSS written by hand)
  docker-compose.yml   runs MySQL, Redis, backend and frontend together
  DEPLOYMENT.md             put it online (free options)
  .github/workflows/ci.yml  GitHub Actions: runs the backend tests and builds the frontend on every push
```

## Demo accounts (created automatically)
| Role | Email | Password |
|---|---|---|
| Customer | `customer@shop.com` | `Customer@123` |
| Admin | `admin@shop.com` | `Admin@12345` |

Demo coupon codes: `WELCOME10` (10% off, min ₹500), `FLAT200` (₹200 off, min ₹1999), `BIGSAVE500` (₹500 off, min ₹10000).

The login page has "Demo customer" / "Demo admin" buttons that fill these in.

## Run it: pick ONE option

### Option 1: Docker (everything in one command)
```bash
docker compose up --build
```
Open http://localhost:3000. API docs: http://localhost:8080/swagger-ui.html

> Upgrading from the earlier version? Run `docker compose down -v` first so the database is recreated.

### Option 2: MySQL + Redis installed on your machine
Start MySQL and Redis, then `mvn spring-boot:run` in `backend/` and `npm run dev` in `frontend/`.

## Try the whole flow (about 3 minutes)
1. Open the shop and browse. Use the category chips, search bar, price filter and sorting.
2. Click a product: see the photo, rating and reviews. Click **Add to cart** (you will be asked to log in).
3. Tap the ♡ on a product to save it to your **wishlist**. Log in as the demo customer, open the cart, change quantities, press **Proceed to checkout**.
4. Enter a delivery address, apply the coupon `WELCOME10`, and place the order. Items are now **reserved**.
5. Pay with card, UPI or net banking (try "Simulate a declined payment" first, the order stays reserved).
6. See the confirmation and the order tracking timeline. Leave another order unpaid for 5 minutes and watch it auto-cancel and restock.
7. Log in as admin: **Admin → Dashboard** (revenue, orders by status, low stock), **Orders** (mark Shipped / Delivered), **Products** (add a product with an image URL), **Users**, **Categories**.
8. Log back in as the customer and write a review on a product you bought. Open **your name (top right)** to edit your profile and change your password.
9. As admin, open **Coupons** and create your own code, then use it on a new order. In **Products**, upload a real photo from your computer.

## Features
**Customer:** wishlist, coupon codes, profile page with change-password, related products, product photos, search, category / price filters, sorting, pagination (URL-based, back button works), product detail with
ratings and reviews, cart with live badge, checkout with address validation, card / UPI / net-banking payment screen with a countdown,
order history, order tracking timeline, cancel unpaid orders, toast notifications, loading skeletons, mobile-friendly layout.

**Admin / Seller:** dashboard with revenue and stock alerts, product CRUD with image preview, order status updates, coupon management, image upload, user enable/disable, categories.

**Backend engineering:** JWT access + rotating refresh tokens, role-based access, Redis caching with eviction,
atomic stock update to prevent overselling, payment idempotency keys, row locking, scheduled auto-cancel of unpaid orders, global error handling,
validation, Swagger, 60+ unit tests, GitHub Actions CI, Docker. Coupons are redeemed with an atomic `UPDATE` (no two buyers can take the last use) and given back when an unpaid order is cancelled. Image uploads check the file's real bytes, not its name.

## Product images
Demo products use the photos in `frontend/public/images/` (one file per product, named after the product keyword in `DataSeeder.java`). If a photo is missing, the shop shows a coloured emoji tile, so nothing ever looks broken.
To use your own pictures: **Admin → Products → Upload image** (JPG, PNG, GIF or WebP, up to 5 MB). Files are saved in `backend/uploads/` (a Docker volume when you use `docker compose`). Or paste any image link.

## Testing
```
cd backend
mvn clean verify
```
- 81 tests: unit tests with Mockito, plus integration tests that start the whole app against a real MySQL container (Testcontainers). **Docker must be running**; without it the integration tests are skipped.
- JaCoCo fails the build below 80% line coverage. The last full run measured 84%. Open `backend/target/site/jacoco/index.html` for the report.

## Measuring
`scripts/measure.py` reproduces the two headline numbers (no extra packages, Python 3.8+):
1. **Overselling:** 300 users check out at the same time (100 at a time) for a product with 100 units. Exactly 100 orders must succeed and stock must end at 0.
2. **Search latency:** first request per product page (Redis miss) against repeated requests (Redis hit).

To get 50,000 demo products, add these two lines under the backend `environment:` in `docker-compose.yml`, then start fresh:
```
SPRING_PROFILES_ACTIVE: seed
APP_SEED_COUNT: "50000"
```
```
docker compose down -v
docker compose up --build        # wait until the backend log says seeding is finished
docker compose exec redis redis-cli FLUSHALL
python scripts/measure.py
```
Use only the numbers the script prints.

