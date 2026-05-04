package com.ecommerce.cart_service;

import com.ecommerce.cart_service.dto.ProductResponse;
import com.ecommerce.cart_service.repository.CartRepository;
import com.ecommerce.cart_service.service.CartService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.reactive.function.client.WebClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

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
        registry.add("spring.config.import", () -> "");
        registry.add("services.product-service.uri", () -> "http://localhost:9999/api/products");
        registry.add("keycloak.token-uri", () -> "http://localhost:9999/token");
        registry.add("keycloak.users-uri", () -> "http://localhost:9999/users");
        registry.add("keycloak.client-id", () -> "test-client");
        registry.add("keycloak.client-secret", () -> "test-secret");
        registry.add("eureka.client.enabled", () -> "false");
        registry.add("spring.security.oauth2.resourceserver.jwt.issuer-uri", () -> "http://localhost/mock");
    }

    @Autowired
    private CartService cartService;

    @Autowired
    private CartRepository cartRepository;

    @MockitoBean
    private ReactiveJwtDecoder jwtDecoder;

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
        cartRepository.deleteAll();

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
        cartService.addToCart("user-it-1", "prod-1", 2).block();

        StepVerifier.create(cartService.getCart("user-it-1"))
                .assertNext(cart -> {
                    assertThat(cart.getUserId()).isEqualTo("user-it-1");
                    assertThat(cart.getItems()).hasSize(1);
                    assertThat(cart.getItems().get(0).getProductId()).isEqualTo("prod-1");
                    assertThat(cart.getItems().get(0).getQuantity()).isEqualTo(2);
                })
                .verifyComplete();
    }

    // -------------------------------------------------------------------------
    // Test 2: remove item persists correctly in Redis
    // -------------------------------------------------------------------------

    @Test
    void removeItem_persistsCorrectly() {
        cartService.addToCart("user-it-2", "prod-1", 3).block();
        cartService.removeItem("user-it-2", "prod-1").block();

        StepVerifier.create(cartService.getCart("user-it-2"))
                .assertNext(cart -> assertThat(cart.getItems()).isEmpty())
                .verifyComplete();
    }

    // -------------------------------------------------------------------------
    // Test 3: clear cart removes key from Redis
    // -------------------------------------------------------------------------

    @Test
    void clearCart_removesFromRedis() {
        cartService.addToCart("user-it-3", "prod-1", 1).block();
        cartService.clearCart("user-it-3").block();

        StepVerifier.create(cartService.getCart("user-it-3"))
                .assertNext(cart -> assertThat(cart.getItems()).isEmpty())
                .verifyComplete();

        assertThat(cartRepository.findById("user-it-3")).isEmpty();
    }
}
