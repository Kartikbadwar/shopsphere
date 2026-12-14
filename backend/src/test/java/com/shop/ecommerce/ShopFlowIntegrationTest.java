package com.shop.ecommerce;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Runs the real app (Spring context, security, JPA, Flyway migrations) against a real MySQL container.
 * Skipped automatically when Docker is not available. Redis caching is switched off for these tests.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers(disabledWithoutDocker = true)
class ShopFlowIntegrationTest {

    @Container
    static final MySQLContainer mysql = new MySQLContainer("mysql:8.4");

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
        registry.add("spring.cache.type", () -> "none");
    }

    @Value("${local.server.port}") int port;
    @Value("${app.admin.email}") String adminEmail;
    @Value("${app.admin.password}") String adminPassword;

    private final HttpClient http = HttpClient.newHttpClient();

    private static final String CHECKOUT = "{\"fullName\":\"Test User\",\"phone\":\"9876543210\","
            + "\"addressLine\":\"12 MG Road\",\"city\":\"Pune\",\"state\":\"Maharashtra\",\"pincode\":\"411001\"}";

    private HttpResponse<String> call(String method, String path, String token, String body) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json");
        if (token != null) b.header("Authorization", "Bearer " + token);
        b.method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    private static String find(String json, String regex) {
        Matcher m = Pattern.compile(regex).matcher(json);
        assertTrue(m.find(), "Pattern " + regex + " not found in: " + json);
        return m.group(1);
    }

    private static boolean ok(HttpResponse<String> r) {
        return r.statusCode() >= 200 && r.statusCode() < 300;
    }

    private String register() throws Exception {
        String email = "user-" + UUID.randomUUID() + "@test.com";
        HttpResponse<String> r = call("POST", "/api/auth/register", null,
                "{\"name\":\"Test User\",\"email\":\"" + email + "\",\"password\":\"Password@123\"}");
        assertTrue(ok(r), "register failed: " + r.body());
        return find(r.body(), "\"accessToken\"\\s*:\\s*\"([^\"]+)\"");
    }

    private String adminToken() throws Exception {
        HttpResponse<String> r = call("POST", "/api/auth/login", null,
                "{\"email\":\"" + adminEmail + "\",\"password\":\"" + adminPassword + "\"}");
        assertTrue(ok(r), "admin login failed: " + r.body());
        return find(r.body(), "\"accessToken\"\\s*:\\s*\"([^\"]+)\"");
    }

    private int stockOf(String productId) throws Exception {
        return Integer.parseInt(find(call("GET", "/api/products/" + productId, null, null).body(),
                "\"stock\"\\s*:\\s*(\\d+)"));
    }

    @Test
    void ordersEndpointRequiresLogin() throws Exception {
        int status = call("GET", "/api/orders", null, null).statusCode();
        assertTrue(status == 401 || status == 403, "expected 401/403 but was " + status);
    }

    @Test
    void customerCanBrowseAddToCartAndPlaceOrder() throws Exception {
        // Own product, so the test does not depend on seed data or on what other tests sold out.
        String productId = createProduct(adminToken(), "499.00", 10);
        String token = register();

        assertTrue(ok(call("GET", "/api/products/" + productId, null, null)), "product should be viewable");
        assertTrue(ok(call("POST", "/api/cart/items", token,
                "{\"productId\":" + productId + ",\"quantity\":1}")), "add to cart failed");
        HttpResponse<String> order = call("POST", "/api/orders", token, CHECKOUT);
        assertTrue(ok(order), "place order failed: " + order.body());

        assertEquals(9, stockOf(productId), "stock should drop by one after the order");
    }

    @Test
    void concurrentCheckoutsNeverOversell() throws Exception {
        String admin = adminToken();
        String categoryId = find(call("GET", "/api/products?size=1", null, null).body(),
                "\"categoryId\"\\s*:\\s*(\\d+)");
        HttpResponse<String> created = call("POST", "/api/products", admin,
                "{\"name\":\"Oversell Test Item\",\"description\":\"stock test\",\"price\":100.00,"
                        + "\"stock\":5,\"categoryId\":" + categoryId + "}");
        assertTrue(ok(created), "create product failed: " + created.body());
        String productId = find(created.body(), "\"id\"\\s*:\\s*(\\d+)");

        int buyers = 20;
        List<String> tokens = new ArrayList<>();
        for (int i = 0; i < buyers; i++) {
            String t = register();
            assertTrue(ok(call("POST", "/api/cart/items", t,
                    "{\"productId\":" + productId + ",\"quantity\":1}")), "add to cart failed");
            tokens.add(t);
        }

        ExecutorService pool = Executors.newFixedThreadPool(buyers);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        for (String t : tokens) {
            Callable<Boolean> task = () -> {
                start.await();
                return ok(call("POST", "/api/orders", t, CHECKOUT));
            };
            results.add(pool.submit(task));
        }
        start.countDown();
        int succeeded = 0;
        for (Future<Boolean> f : results) if (f.get()) succeeded++;
        pool.shutdown();

        assertEquals(5, succeeded, "exactly the available stock may be sold");
        assertEquals(0, stockOf(productId), "stock must end at zero, never negative");
    }

    // ---------------------------------------------------------------- more flows

    private String createProduct(String adminToken, String price, int stock) throws Exception {
        String categoryId = find(call("GET", "/api/products?size=1", null, null).body(),
                "\"categoryId\"\\s*:\\s*(\\d+)");
        HttpResponse<String> r = call("POST", "/api/products", adminToken,
                "{\"name\":\"IT Item " + UUID.randomUUID().toString().substring(0, 8) + "\",\"description\":\"test\","
                        + "\"price\":" + price + ",\"stock\":" + stock + ",\"categoryId\":" + categoryId + "}");
        assertTrue(ok(r), "create product failed: " + r.body());
        return find(r.body(), "\"id\"\\s*:\\s*(\\d+)");
    }

    @Test
    void registerLoginAndRefreshToken() throws Exception {
        String email = "refresh-" + UUID.randomUUID() + "@test.com";
        assertTrue(ok(call("POST", "/api/auth/register", null,
                "{\"name\":\"Refresh User\",\"email\":\"" + email + "\",\"password\":\"Password@123\"}")));
        HttpResponse<String> login = call("POST", "/api/auth/login", null,
                "{\"email\":\"" + email + "\",\"password\":\"Password@123\"}");
        assertTrue(ok(login), "login failed: " + login.body());
        String refresh = find(login.body(), "\"refreshToken\"\\s*:\\s*\"([^\"]+)\"");

        HttpResponse<String> renewed = call("POST", "/api/auth/refresh", null, "{\"refreshToken\":\"" + refresh + "\"}");
        assertTrue(ok(renewed), "refresh failed: " + renewed.body());
        find(renewed.body(), "\"accessToken\"\\s*:\\s*\"([^\"]+)\"");
    }

    @Test
    void wrongPasswordIsRejected() throws Exception {
        String email = "wrongpw-" + UUID.randomUUID() + "@test.com";
        call("POST", "/api/auth/register", null,
                "{\"name\":\"Wrong Pw\",\"email\":\"" + email + "\",\"password\":\"Password@123\"}");
        int status = call("POST", "/api/auth/login", null,
                "{\"email\":\"" + email + "\",\"password\":\"not-the-password\"}").statusCode();
        assertTrue(status == 400 || status == 401 || status == 403, "expected a rejection but was " + status);
    }

    @Test
    void productSearchFiltersAndPaginates() throws Exception {
        String page = call("GET", "/api/products?size=5&page=0&sortBy=price&direction=asc", null, null).body();
        assertEquals("5", find(page, "\"size\"\\s*:\\s*(\\d+)"));
        assertTrue(Integer.parseInt(find(page, "\"totalPages\"\\s*:\\s*(\\d+)")) >= 2, "demo data should span several pages");

        String filtered = call("GET", "/api/products?q=Yoga", null, null).body();
        assertTrue(filtered.contains("Yoga Mat"), "search should find the seeded yoga mat");
    }

    @Test
    void customerCannotCreateProductsOrListCoupons() throws Exception {
        String customer = register();
        int create = call("POST", "/api/products", customer,
                "{\"name\":\"Nope\",\"price\":10,\"stock\":1,\"categoryId\":1}").statusCode();
        assertEquals(403, create);
        assertEquals(403, call("GET", "/api/admin/coupons", customer, null).statusCode());
        assertTrue(ok(call("GET", "/api/admin/coupons", adminToken(), null)), "admin should be able to list coupons");
    }

    @Test
    void checkoutWithEmptyCartIsRejected() throws Exception {
        int status = call("POST", "/api/orders", register(), CHECKOUT).statusCode();
        assertTrue(status >= 400 && status < 500, "expected a client error but was " + status);
    }

    @Test
    void cancellingAnOrderRestoresStock() throws Exception {
        String admin = adminToken();
        String productId = createProduct(admin, "250.00", 10);
        String customer = register();

        assertTrue(ok(call("POST", "/api/cart/items", customer, "{\"productId\":" + productId + ",\"quantity\":2}")));
        HttpResponse<String> order = call("POST", "/api/orders", customer, CHECKOUT);
        assertTrue(ok(order), "place order failed: " + order.body());
        assertEquals(8, stockOf(productId));

        String orderId = find(order.body(), "\"id\"\\s*:\\s*(\\d+)");
        assertTrue(ok(call("POST", "/api/orders/" + orderId + "/cancel", customer, null)), "cancel failed");
        assertEquals(10, stockOf(productId), "cancelling must give the stock back");
    }

    @Test
    void couponReducesOrderTotal() throws Exception {
        String admin = adminToken();
        String productId = createProduct(admin, "1000.00", 5);
        String customer = register();
        assertTrue(ok(call("POST", "/api/cart/items", customer, "{\"productId\":" + productId + ",\"quantity\":1}")));

        HttpResponse<String> quote = call("POST", "/api/coupons/validate", customer, "{\"code\":\"WELCOME10\"}");
        assertTrue(ok(quote), "coupon validate failed: " + quote.body());
        assertTrue(find(quote.body(), "\"discount\"\\s*:\\s*(\\d+(?:\\.\\d+)?)").startsWith("100"), "10% of 1000 is 100");

        String withCoupon = CHECKOUT.replace("\"pincode\"", "\"couponCode\":\"WELCOME10\",\"pincode\"");
        HttpResponse<String> order = call("POST", "/api/orders", customer, withCoupon);
        assertTrue(ok(order), "place order failed: " + order.body());
        assertTrue(find(order.body(), "\"discountAmount\"\\s*:\\s*(\\d+(?:\\.\\d+)?)").startsWith("100"));
    }

    // ---------------------------------------------------------------- wishlist, reviews, cart, order history

    @Test
    void wishlistAddListAndRemove() throws Exception {
        String productId = createProduct(adminToken(), "300.00", 5);
        String name = find(call("GET", "/api/products/" + productId, null, null).body(), "\"name\"\\s*:\\s*\"([^\"]+)\"");
        String customer = register();

        assertTrue(ok(call("PUT", "/api/wishlist/" + productId, customer, null)), "add to wishlist failed");
        assertTrue(call("GET", "/api/wishlist", customer, null).body().contains(name), "wishlist should list the product");

        assertTrue(ok(call("DELETE", "/api/wishlist/" + productId, customer, null)), "remove from wishlist failed");
        assertFalse(call("GET", "/api/wishlist", customer, null).body().contains(name), "wishlist should be empty again");
    }

    @Test
    void postingAReviewTwiceUpdatesTheSameReview() throws Exception {
        String productId = createProduct(adminToken(), "300.00", 5);
        String customer = register();

        assertTrue(ok(call("POST", "/api/products/" + productId + "/reviews", customer,
                "{\"rating\":4,\"comment\":\"Good value\"}")), "first review failed");
        String first = call("GET", "/api/products/" + productId + "/reviews", null, null).body();
        assertEquals(1, Integer.parseInt(find(first, "\"count\"\\s*:\\s*(\\d+)")));
        assertEquals(4.0, Double.parseDouble(find(first, "\"average\"\\s*:\\s*([\\d.]+)")), 0.001);

        assertTrue(ok(call("POST", "/api/products/" + productId + "/reviews", customer,
                "{\"rating\":2,\"comment\":\"Changed my mind\"}")), "second review failed");
        String second = call("GET", "/api/products/" + productId + "/reviews", null, null).body();
        assertEquals(1, Integer.parseInt(find(second, "\"count\"\\s*:\\s*(\\d+)")), "still one review per user");
        assertEquals(2.0, Double.parseDouble(find(second, "\"average\"\\s*:\\s*([\\d.]+)")), 0.001);
    }

    @Test
    void reviewRatingOutsideOneToFiveIsRejected() throws Exception {
        String productId = createProduct(adminToken(), "300.00", 5);
        int status = call("POST", "/api/products/" + productId + "/reviews", register(),
                "{\"rating\":9,\"comment\":\"too high\"}").statusCode();
        assertEquals(400, status);
    }

    @Test
    void cartTotalFollowsQuantityAndRemovingAnItemEmptiesIt() throws Exception {
        String productId = createProduct(adminToken(), "250.00", 10);
        String customer = register();

        assertTrue(ok(call("POST", "/api/cart/items", customer, "{\"productId\":" + productId + ",\"quantity\":2}")));
        String cart = call("GET", "/api/cart", customer, null).body();
        assertTrue(find(cart, "\"total\"\\s*:\\s*(\\d+(?:\\.\\d+)?)").startsWith("500"), "2 x 250 should total 500");

        assertTrue(ok(call("DELETE", "/api/cart/items/" + productId, customer, null)), "remove item failed");
        assertTrue(call("GET", "/api/cart", customer, null).body().contains("\"items\":[]"), "cart should be empty");
    }

    @Test
    void placedOrderAppearsInOrderHistory() throws Exception {
        String productId = createProduct(adminToken(), "250.00", 5);
        String customer = register();
        assertTrue(ok(call("POST", "/api/cart/items", customer, "{\"productId\":" + productId + ",\"quantity\":1}")));
        HttpResponse<String> order = call("POST", "/api/orders", customer, CHECKOUT);
        assertTrue(ok(order), "place order failed: " + order.body());
        String orderId = find(order.body(), "\"id\"\\s*:\\s*(\\d+)");

        String history = call("GET", "/api/orders", customer, null).body();
        assertTrue(Pattern.compile("\"id\"\\s*:\\s*" + orderId + "\\b").matcher(history).find(),
                "the new order should be in the customer's history");
    }

    @Test
    void anotherCustomerCannotReadMyOrder() throws Exception {
        String productId = createProduct(adminToken(), "250.00", 5);
        String owner = register();
        assertTrue(ok(call("POST", "/api/cart/items", owner, "{\"productId\":" + productId + ",\"quantity\":1}")));
        String orderId = find(call("POST", "/api/orders", owner, CHECKOUT).body(), "\"id\"\\s*:\\s*(\\d+)");

        int status = call("GET", "/api/orders/" + orderId, register(), null).statusCode();
        assertTrue(status == 403 || status == 404, "expected 403/404 but was " + status);
    }
}
