package com.ecommerce.cart_service;

import com.ecommerce.cart_service.dto.ProductResponse;
import com.ecommerce.cart_service.model.Cart;
import com.ecommerce.cart_service.repository.CartRepository;
import com.ecommerce.cart_service.service.CartService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.reactive.function.client.WebClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.when;

@SpringBootTest
@Testcontainers
class CartServiceIntegrationTest {

    @Container
    @SuppressWarnings("resource")
    static GenericContainer<?> redis = new GenericContainer<>("redis:7-alpine")
            .withExposedPorts(6379);

    @DynamicPropertySource
    static void redisProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", () -> redis.getMappedPort(6379));
        // Prevent loading .env file so tests remain self-contained
        registry.add("spring.config.import", () -> "");
        // Provide placeholder values for required @Value fields
        registry.add("services.product-service.uri", () -> "http://localhost:9999/api/products");
        registry.add("keycloak.token-uri", () -> "http://localhost:9999/token");
        registry.add("keycloak.users-uri", () -> "http://localhost:9999/users");
        registry.add("keycloak.client-id", () -> "test-client");
        registry.add("keycloak.client-secret", () -> "test-secret");
        // Disable Eureka registration during tests
        registry.add("eureka.client.enabled", () -> "false");
    }

    @Autowired
    private CartService cartService;

    @Autowired
    private CartRepository cartRepository;

    // Mock the WebClient.Builder so the service can be wired but product calls
    // are controlled per-test via the spec mocks below.
    @MockitoBean
    private WebClient.Builder webClientBuilder;

    @MockitoBean
    @SuppressWarnings("rawtypes")
    private WebClient.RequestHeadersUriSpec requestHeadersUriSpec;

    @MockitoBean
    @SuppressWarnings("rawtypes")
    private WebClient.RequestHeadersSpec requestHeadersSpec;

    @MockitoBean
    private WebClient.ResponseSpec responseSpec;

    @MockitoBean
    private WebClient webClient;

    @BeforeEach
    void setUp() {
        // Clear Redis between tests
        cartRepository.deleteAll();

        // Wire WebClient chain so addToCart can call the product-service
        when(webClientBuilder.build()).thenReturn(webClient);
        // doReturn avoids the wildcard-capture mismatch that when(...).thenReturn(...) produces
        // for RequestHeadersUriSpec<?>.
        doReturn(requestHeadersUriSpec).when(webClient).get();
        when(requestHeadersUriSpec.uri(anyString(), anyString())).thenReturn(requestHeadersSpec);
        when(requestHeadersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.onStatus(any(), any())).thenReturn(responseSpec);
        when(responseSpec.bodyToMono(ProductResponse.class))
                .thenReturn(Mono.just(new ProductResponse("prod-1", "Widget", new BigDecimal("9.99"))));
    }

    // -------------------------------------------------------------------------
    // Test 1: add item and retrieve from Redis
    // -------------------------------------------------------------------------

    @Test
    void addAndRetrieveCart_success() {
        cartService.addToCart("user-it-1", "prod-1", 2);

        Cart retrieved = cartService.getCart("user-it-1");

        assertThat(retrieved.getUserId()).isEqualTo("user-it-1");
        assertThat(retrieved.getItems()).hasSize(1);
        assertThat(retrieved.getItems().get(0).getProductId()).isEqualTo("prod-1");
        assertThat(retrieved.getItems().get(0).getQuantity()).isEqualTo(2);
    }

    // -------------------------------------------------------------------------
    // Test 2: remove item persists correctly in Redis
    // -------------------------------------------------------------------------

    @Test
    void removeItem_persistsCorrectly() {
        cartService.addToCart("user-it-2", "prod-1", 3);

        cartService.removeItem("user-it-2", "prod-1");

        Cart cart = cartService.getCart("user-it-2");
        assertThat(cart.getItems()).isEmpty();
    }

    // -------------------------------------------------------------------------
    // Test 3: clear cart removes key from Redis
    // -------------------------------------------------------------------------

    @Test
    void clearCart_removesFromRedis() {
        cartService.addToCart("user-it-3", "prod-1", 1);

        cartService.clearCart("user-it-3");

        // getCart returns a new empty cart when nothing is found in Redis
        Cart cart = cartService.getCart("user-it-3");
        assertThat(cart.getItems()).isEmpty();
        // Confirm the key is gone from the repository
        assertThat(cartRepository.findById("user-it-3")).isEmpty();
    }
}
