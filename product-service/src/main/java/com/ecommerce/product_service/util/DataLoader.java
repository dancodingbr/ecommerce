package com.ecommerce.product_service.util;

import com.ecommerce.product_service.model.Product;
import com.ecommerce.product_service.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
@RequiredArgsConstructor
public class DataLoader implements CommandLineRunner {

    private final ProductRepository productRepository;

    @Override
    public void run(String... args) throws Exception {
        // Only load data if the database is empty to prevent duplicates
        if (productRepository.count() < 1) {
            Product product1 = Product.builder()
                    .name("iPhone 15")
                    .description("Latest Apple smartphone")
                    .price(new BigDecimal("999.99"))
                    .category("Smartphone")
                    .build();

            Product product2 = Product.builder()
                    .name("MacBook Pro")
                    .description("M3 Pro Chip, 16GB RAM")
                    .price(new BigDecimal("1999.99"))
                    .category("Laptop")
                    .build();

            Product product3 = Product.builder()
                    .name("Sony WH-1000XM5")
                    .description("Noise cancelling headphones")
                    .price(new BigDecimal("349.99"))
                    .category("Audio")
                    .build();

            productRepository.saveAll(List.of(product1, product2, product3));
            System.out.println("✅ Database seeded with initial product data!");
        } else {
            System.out.println("ℹ️ Database already contains data. Skipping seed.");
        }
    }
}
