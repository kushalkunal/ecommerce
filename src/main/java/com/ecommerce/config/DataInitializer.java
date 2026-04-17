package com.ecommerce.config;

import com.ecommerce.entity.Cart;
import com.ecommerce.entity.Product;
import com.ecommerce.entity.User;
import com.ecommerce.repository.CartRepository;
import com.ecommerce.repository.ProductRepository;
import com.ecommerce.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final CartRepository cartRepository;
    private final ProductRepository productRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedAdminUser();
        seedProducts();
    }

    // ── Admin User ────────────────────────────────────────────
    private void seedAdminUser() {
        if (userRepository.existsByEmail("admin@ecommerce.com")) return;

        User admin = User.builder()
                .email("admin@ecommerce.com")
                .password(passwordEncoder.encode("admin@1234"))
                .firstName("Super")
                .lastName("Admin")
                .role(User.Role.ADMIN)
                .build();
        admin = userRepository.save(admin);
        cartRepository.save(Cart.builder().user(admin).build());
        log.info("Admin user seeded → email: admin@ecommerce.com | password: admin@1234");

        User demo = User.builder()
                .email("customer@ecommerce.com")
                .password(passwordEncoder.encode("customer@1234"))
                .firstName("Demo")
                .lastName("Customer")
                .role(User.Role.CUSTOMER)
                .build();
        demo = userRepository.save(demo);
        cartRepository.save(Cart.builder().user(demo).build());
        log.info("Demo customer seeded → email: customer@ecommerce.com | password: customer@1234");
    }

    // ── Sample Products ───────────────────────────────────────
    private void seedProducts() {
        if (productRepository.count() > 0) return;

        List<Product> products = List.of(
            // Electronics
            product("iPhone 15 Pro", "Apple flagship smartphone with A17 Pro chip",
                    "99999.00", 30, "Electronics", "https://picsum.photos/seed/iphone/400/300"),
            product("Samsung Galaxy S24", "Android flagship with Snapdragon 8 Gen 3",
                    "79999.00", 25, "Electronics", "https://picsum.photos/seed/samsung/400/300"),
            product("Sony WH-1000XM5", "Industry-leading noise cancelling headphones",
                    "29999.00", 50, "Electronics", "https://picsum.photos/seed/sony/400/300"),
            product("MacBook Air M3", "Lightweight laptop with Apple M3 chip, 16GB RAM",
                    "119999.00", 15, "Electronics", "https://picsum.photos/seed/macbook/400/300"),

            // Clothing
            product("Nike Air Force 1", "Classic white leather sneakers",
                    "8999.00", 100, "Clothing", "https://picsum.photos/seed/nike/400/300"),
            product("Levi's 511 Jeans", "Slim fit stretch jeans in dark blue",
                    "3999.00", 80, "Clothing", "https://picsum.photos/seed/levis/400/300"),
            product("Adidas Ultraboost 22", "Performance running shoes with Boost cushioning",
                    "12999.00", 60, "Clothing", "https://picsum.photos/seed/adidas/400/300"),

            // Books
            product("Clean Code", "A handbook of agile software craftsmanship by Robert C. Martin",
                    "799.00", 200, "Books", "https://picsum.photos/seed/cleancode/400/300"),
            product("System Design Interview", "An Insider's Guide by Alex Xu — Vol 1 & 2",
                    "1299.00", 150, "Books", "https://picsum.photos/seed/systemdesign/400/300"),
            product("Spring Boot in Action", "Practical guide to Spring Boot development",
                    "999.00", 120, "Books", "https://picsum.photos/seed/springbook/400/300"),

            // Home & Kitchen
            product("Instant Pot Duo 7-in-1", "Multi-use programmable pressure cooker 6 Qt",
                    "7499.00", 40, "Home & Kitchen", "https://picsum.photos/seed/instantpot/400/300"),
            product("Dyson V15 Detect", "Cordless vacuum with laser dust detection",
                    "44999.00", 20, "Home & Kitchen", "https://picsum.photos/seed/dyson/400/300")
        );

        productRepository.saveAll(products);
        log.info("Seeded {} demo products across 4 categories", products.size());
    }

    private Product product(String name, String desc, String price,
                            int stock, String category, String imageUrl) {
        return Product.builder()
                .name(name)
                .description(desc)
                .price(new BigDecimal(price))
                .stockQuantity(stock)
                .category(category)
                .imageUrl(imageUrl)
                .active(true)
                .build();
    }
}
