package com.shop.ecommerce.seed;

import com.shop.ecommerce.repository.CategoryRepository;
import com.shop.ecommerce.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Inserts dummy products so you can measure search/caching performance on a realistic data size.
 * Run with:  --spring.profiles.active=seed   (optionally --app.seed.count=100000)
 */
@Slf4j
@Component
@Profile("seed")
@Order(2)
@RequiredArgsConstructor
public class BulkProductSeeder implements CommandLineRunner {

    private final JdbcTemplate jdbc;
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;

    @Value("${app.seed.count:50000}") private int count;
    @Value("${app.admin.email}") private String adminEmail;

    @Override
    public void run(String... args) {
        Long existing = jdbc.queryForObject("select count(*) from products", Long.class);
        if (existing != null && existing >= count) {
            log.info("Products already seeded ({}), skipping", existing);
            return;
        }
        Long sellerId = userRepository.findByEmail(adminEmail).orElseThrow().getId();
        List<Long> categoryIds = categoryRepository.findAll().stream().map(c -> c.getId()).toList();
        String[] adjectives = {"Smart", "Premium", "Classic", "Ultra", "Eco", "Pro", "Mini", "Deluxe"};
        String[] nouns = {"Phone", "Laptop", "Shirt", "Shoes", "Blender", "Novel", "Racket", "Cream", "Watch", "Lamp"};
        Random rnd = new Random(42);
        Timestamp now = Timestamp.from(Instant.now());

        String sql = "insert into products (name, description, price, stock, active, category_id, seller_id, created_at) "
                + "values (?,?,?,?,?,?,?,?)";
        int batchSize = 1000;
        for (int start = 0; start < count; start += batchSize) {
            List<Object[]> batch = new ArrayList<>();
            for (int i = start; i < Math.min(start + batchSize, count); i++) {
                String name = adjectives[rnd.nextInt(adjectives.length)] + " " + nouns[rnd.nextInt(nouns.length)] + " " + i;
                batch.add(new Object[]{name, "Sample description for " + name,
                        10 + rnd.nextInt(99990) / 100.0, 10 + rnd.nextInt(500), true,
                        categoryIds.get(rnd.nextInt(categoryIds.size())), sellerId, now});
            }
            jdbc.batchUpdate(sql, batch);
        }
        log.info("Seeded {} products", count);
    }
}
