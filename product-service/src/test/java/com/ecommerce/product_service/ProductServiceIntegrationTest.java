package com.ecommerce.product_service;

import com.ecommerce.product_service.dto.ProductRequest;
import com.ecommerce.product_service.dto.ProductResponse;
import com.ecommerce.product_service.exception.ProductNotFoundException;
import com.ecommerce.product_service.model.Product;
import com.ecommerce.product_service.repository.ProductRepository;
import com.ecommerce.product_service.service.ProductService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Testcontainers
class ProductServiceIntegrationTest {

    @Container
    static MongoDBContainer mongoDBContainer = new MongoDBContainer("mongo:7.0");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", mongoDBContainer::getReplicaSetUrl);
        registry.add("spring.config.import", () -> "");
        registry.add("eureka.client.enabled", () -> "false");
    }

    @Autowired
    private ProductService productService;

    @Autowired
    private ProductRepository productRepository;

    @AfterEach
    void cleanUp() {
        productRepository.deleteAll();
    }

    private ProductRequest sampleRequest(String name, int stock) {
        return new ProductRequest(name, "Description of " + name,
                new BigDecimal("9.99"), stock, "SKU-" + name.toUpperCase(), "Gadgets");
    }

    @Test
    void createProduct_success_persisted() {
        productService.createProduct(sampleRequest("Widget", 10));

        List<Product> all = productRepository.findAll();
        assertThat(all).hasSize(1);
        assertThat(all.get(0).getName()).isEqualTo("Widget");
        assertThat(all.get(0).getStockQuantity()).isEqualTo(10);
    }

    @Test
    void updateProduct_success_fieldsUpdated() {
        productService.createProduct(sampleRequest("OldWidget", 5));
        String id = productRepository.findAll().get(0).getId();

        ProductRequest update = new ProductRequest("NewWidget", "New desc",
                new BigDecimal("19.99"), 20, "SKU-NEW", "Electronics");
        productService.updateProduct(id, update);

        Product updated = productRepository.findById(id).orElseThrow();
        assertThat(updated.getName()).isEqualTo("NewWidget");
        assertThat(updated.getPrice()).isEqualByComparingTo("19.99");
        assertThat(updated.getStockQuantity()).isEqualTo(20);
    }

    @Test
    void updateProduct_notFound_throwsException() {
        assertThatThrownBy(() -> productService.updateProduct("nonexistent-id", sampleRequest("X", 1)))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Product not found");
    }

    @Test
    void deleteProduct_success_removedFromDB() {
        productService.createProduct(sampleRequest("ToDelete", 3));
        String id = productRepository.findAll().get(0).getId();

        productService.deleteProduct(id);

        assertThat(productRepository.findById(id)).isEmpty();
    }

    @Test
    void getAllAvailableProducts_returnsOnlyInStock() {
        productService.createProduct(sampleRequest("InStock", 5));
        productService.createProduct(sampleRequest("OutOfStock", 0));

        List<ProductResponse> available = productService.getAllAvailableProducts();

        assertThat(available).hasSize(1);
        assertThat(available.get(0).name()).isEqualTo("InStock");
    }

    @Test
    void findAllByIds_returnsMatchingProducts() {
        productService.createProduct(sampleRequest("Alpha", 2));
        productService.createProduct(sampleRequest("Beta", 2));
        productService.createProduct(sampleRequest("Gamma", 2));

        List<String> all = productRepository.findAll().stream().map(Product::getId).toList();
        List<String> twoIds = all.subList(0, 2);

        List<ProductResponse> result = productService.findAllByIds(twoIds);

        assertThat(result).hasSize(2);
        assertThat(result).extracting(ProductResponse::id).containsExactlyInAnyOrderElementsOf(twoIds);
    }

    @Test
    void getProductById_notFound_throwsProductNotFoundException() {
        assertThatThrownBy(() -> productService.getProductById("ghost-id"))
                .isInstanceOf(ProductNotFoundException.class);
    }
}
