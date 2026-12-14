package com.shop.ecommerce.seed;

import com.shop.ecommerce.entity.Category;
import com.shop.ecommerce.entity.Coupon;
import com.shop.ecommerce.entity.DiscountType;
import com.shop.ecommerce.entity.Product;
import com.shop.ecommerce.entity.Review;
import com.shop.ecommerce.entity.Role;
import com.shop.ecommerce.entity.User;
import com.shop.ecommerce.repository.CategoryRepository;
import com.shop.ecommerce.repository.CouponRepository;
import com.shop.ecommerce.repository.ProductRepository;
import com.shop.ecommerce.repository.ReviewRepository;
import com.shop.ecommerce.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * On first start: creates the admin account, a demo customer, default categories,
 * ~30 demo products (with photos) and a few sample reviews.
 */
@Slf4j
@Component
@Order(1)
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final ReviewRepository reviewRepository;
    private final CouponRepository couponRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.email}") private String adminEmail;
    @Value("${app.admin.password}") private String adminPassword;
    @Value("${app.seed.demo-products:true}") private boolean demoProducts;

    public static final String DEMO_CUSTOMER_EMAIL = "customer@shop.com";
    public static final String DEMO_CUSTOMER_PASSWORD = "Customer@123";

    /** image = a search keyword; the photo is /images/<keyword>.jpg in frontend/public/images. */
    private record Demo(String name, String description, String price, int stock, String category, String image) {}

    private static final List<Demo> DEMO = List.of(
        new Demo("Wireless Bluetooth Headphones", "Over-ear, 30-hour battery, active noise cancellation.", "3499.00", 40, "Electronics", "headphones"),
        new Demo("Smartphone 128GB", "6.5-inch AMOLED display, 50MP camera, fast charging.", "18999.00", 25, "Electronics", "smartphone"),
        new Demo("Laptop 15.6 inch", "16GB RAM, 512GB SSD, Full HD display.", "47999.00", 12, "Electronics", "laptop"),
        new Demo("Smart Watch", "Heart-rate tracking, GPS, 7-day battery.", "4999.00", 60, "Electronics", "smartwatch"),
        new Demo("Portable Power Bank 20000mAh", "Dual USB output with fast charging.", "1799.00", 100, "Electronics", "powerbank"),
        new Demo("Mechanical Keyboard", "RGB backlight, blue switches, full size.", "2599.00", 35, "Electronics", "keyboard"),
        new Demo("Men's Cotton T-Shirt", "Regular fit, 100% cotton, available in multiple colours.", "499.00", 200, "Fashion", "tshirt"),
        new Demo("Women's Denim Jacket", "Classic fit with button closure.", "1999.00", 45, "Fashion", "jacket"),
        new Demo("Running Shoes", "Lightweight mesh with cushioned sole.", "2799.00", 70, "Fashion", "sneakers"),
        new Demo("Leather Wallet", "Slim bifold with 6 card slots.", "799.00", 90, "Fashion", "wallet"),
        new Demo("Sunglasses UV400", "Polarised lenses with a metal frame.", "999.00", 55, "Fashion", "sunglasses"),
        new Demo("Backpack 30L", "Water-resistant with laptop compartment.", "1599.00", 80, "Fashion", "backpack"),
        new Demo("Non-stick Cookware Set", "5-piece set, induction compatible.", "2999.00", 30, "Home & Kitchen", "cookware"),
        new Demo("Electric Kettle 1.5L", "Stainless steel with auto shut-off.", "1199.00", 65, "Home & Kitchen", "kettle"),
        new Demo("Mixer Grinder 750W", "3 jars with overload protection.", "3299.00", 28, "Home & Kitchen", "blender"),
        new Demo("LED Desk Lamp", "Adjustable brightness with USB charging port.", "899.00", 75, "Home & Kitchen", "lamp"),
        new Demo("Cotton Bedsheet Set", "King size with 2 pillow covers.", "1499.00", 50, "Home & Kitchen", "bedding"),
        new Demo("Clean Code", "A handbook of agile software craftsmanship.", "899.00", 40, "Books", "book-open"),
        new Demo("Badminton Racket Set", "Two lightweight rackets with shuttlecocks and a carry bag.", "1299.00", 50, "Sports", "badminton"),
        new Demo("Wireless Mouse", "Ergonomic 2.4GHz wireless mouse with silent clicks.", "799.00", 80, "Electronics", "mouse"),
        new Demo("Air Fryer 4L", "Oil-free cooking with digital controls and 8 presets.", "5499.00", 30, "Home & Kitchen", "airfryer"),
        new Demo("Bluetooth Speaker", "Portable waterproof speaker with 12 hours of playtime.", "1999.00", 60, "Electronics", "speaker"),
        new Demo("Yoga Mat 6mm", "Anti-slip with a carry strap.", "699.00", 110, "Sports", "yoga"),
        new Demo("Cricket Bat (English Willow)", "Full size, grade 2 willow.", "4999.00", 15, "Sports", "cricket"),
        new Demo("Adjustable Dumbbell Set", "2 x 10kg with a storage case.", "3499.00", 25, "Sports", "dumbbell"),
        new Demo("Football Size 5", "Machine-stitched match ball.", "799.00", 85, "Sports", "football"),
        new Demo("Skipping Rope", "Speed rope with ball bearings.", "249.00", 150, "Sports", "skipping-rope"),
        new Demo("Vitamin C Face Serum", "30ml, brightening, for all skin types.", "599.00", 90, "Beauty", "skincare"),
        new Demo("Sunscreen SPF 50", "Lightweight, non-greasy, 100ml.", "449.00", 130, "Beauty", "sunscreen"),
        new Demo("Hair Dryer 1800W", "Two speed settings with a cool shot button.", "1299.00", 40, "Beauty", "hairdryer")
    );

    private record SampleReview(String user, int productIndex, int rating, String text) {}

    private static final List<String> REVIEWERS = List.of("Aarav Sharma", "Priya Nair", "Rohan Mehta");

    private static final List<SampleReview> REVIEWS = List.of(
        new SampleReview("Aarav Sharma", 0, 5, "Superb sound and the noise cancellation really works on my commute."),
        new SampleReview("Priya Nair", 0, 4, "Comfortable for long hours. Battery easily lasts the week."),
        new SampleReview("Rohan Mehta", 0, 4, "Great value for the price."),
        new SampleReview("Aarav Sharma", 1, 5, "Smooth performance and the camera is excellent in low light."),
        new SampleReview("Priya Nair", 1, 4, "Fast charging is a lifesaver. Display is bright and sharp."),
        new SampleReview("Rohan Mehta", 2, 5, "Boots in seconds and handles my coding work easily."),
        new SampleReview("Priya Nair", 3, 4, "Accurate heart-rate tracking and a good battery."),
        new SampleReview("Aarav Sharma", 8, 5, "Very light and comfortable, perfect for daily runs."),
        new SampleReview("Rohan Mehta", 17, 5, "A must-read for every developer."),
        new SampleReview("Priya Nair", 17, 5, "Practical advice explained clearly."),
        new SampleReview("Aarav Sharma", 19, 5, "Changed how I plan my day. Easy and inspiring read."),
        new SampleReview("Rohan Mehta", 22, 4, "Good grip and thick enough for floor workouts."),
        new SampleReview("Priya Nair", 27, 5, "My skin looks brighter after two weeks.")
    );

    private static String imageUrl(Demo d, int index) {
        return "/images/" + d.image() + ".jpg";
    }

    @Override
    public void run(String... args) {
        User admin = userRepository.findByEmail(adminEmail).orElseGet(() -> {
            User a = new User();
            a.setName("Administrator");
            a.setEmail(adminEmail);
            a.setPassword(passwordEncoder.encode(adminPassword));
            a.setRole(Role.ADMIN);
            log.info("Created admin user {}", adminEmail);
            return userRepository.save(a);
        });

        if (categoryRepository.count() == 0) {
            for (String name : List.of("Electronics", "Fashion", "Home & Kitchen", "Books", "Sports", "Beauty")) {
                Category c = new Category();
                c.setName(name);
                categoryRepository.save(c);
            }
        }

        if (!demoProducts) return;

        if (userRepository.findByEmail(DEMO_CUSTOMER_EMAIL).isEmpty()) {
            userRepository.save(newUser("Demo Customer", DEMO_CUSTOMER_EMAIL, DEMO_CUSTOMER_PASSWORD, Role.CUSTOMER));
            log.info("Created demo customer {}", DEMO_CUSTOMER_EMAIL);
        }

        if (productRepository.count() == 0) {
            Map<String, Category> byName = categoryRepository.findAll().stream()
                    .collect(Collectors.toMap(Category::getName, Function.identity()));
            for (int i = 0; i < DEMO.size(); i++) {
                Demo d = DEMO.get(i);
                Category category = byName.get(d.category());
                if (category == null) continue;
                Product p = new Product();
                p.setName(d.name());
                p.setDescription(d.description());
                p.setPrice(new BigDecimal(d.price()));
                p.setStock(d.stock());
                p.setImageUrl(imageUrl(d, i));
                p.setCategory(category);
                p.setSeller(admin);
                productRepository.save(p);
            }
            log.info("Seeded {} demo products", DEMO.size());
        } else {
            // database from an older version: add photos to demo products that have none
            for (int i = 0; i < DEMO.size(); i++) {
                for (Product p : productRepository.findByNameAndImageUrlIsNull(DEMO.get(i).name())) {
                    p.setImageUrl(imageUrl(DEMO.get(i), i));
                    productRepository.save(p);
                }
            }
        }

        seedReviews();
        seedCoupons();
    }

    private void seedCoupons() {
        if (couponRepository.count() > 0) return;
        couponRepository.save(coupon("WELCOME10", DiscountType.PERCENT, "10", "500", "500", null));
        couponRepository.save(coupon("FLAT200", DiscountType.FLAT, "200", "1999", null, null));
        couponRepository.save(coupon("BIGSAVE500", DiscountType.FLAT, "500", "10000", null, 100));
        log.info("Seeded demo coupons: WELCOME10, FLAT200, BIGSAVE500");
    }

    private Coupon coupon(String code, DiscountType type, String value, String min, String max, Integer limit) {
        Coupon c = new Coupon();
        c.setCode(code);
        c.setDiscountType(type);
        c.setDiscountValue(new BigDecimal(value));
        c.setMinOrderAmount(new BigDecimal(min));
        c.setMaxDiscount(max == null ? null : new BigDecimal(max));
        c.setUsageLimit(limit);
        return c;
    }

    private void seedReviews() {
        if (reviewRepository.count() > 0) return;
        Map<String, User> users = new java.util.HashMap<>();
        for (String name : REVIEWERS) {
            String email = name.toLowerCase().replace(' ', '.') + "@example.com";
            // random password: these accounts only exist to author the sample reviews
            User u = userRepository.findByEmail(email).orElseGet(() ->
                    userRepository.save(newUser(name, email, UUID.randomUUID().toString(), Role.CUSTOMER)));
            users.put(name, u);
        }
        int created = 0;
        for (SampleReview sr : REVIEWS) {
            List<Product> found = productRepository.findByName(DEMO.get(sr.productIndex()).name());
            if (found.isEmpty()) continue;
            Product p = found.get(0);
            Review r = new Review();
            r.setProduct(p);
            r.setUser(users.get(sr.user()));
            r.setRating(sr.rating());
            r.setComment(sr.text());
            reviewRepository.save(r);
            created++;
        }
        log.info("Seeded {} sample reviews", created);
    }

    private User newUser(String name, String email, String rawPassword, Role role) {
        User u = new User();
        u.setName(name);
        u.setEmail(email);
        u.setPassword(passwordEncoder.encode(rawPassword));
        u.setRole(role);
        return u;
    }
}
