package com.ecommerce.cart_service.controller;

import com.ecommerce.cart_service.dto.CartItemRequest;
import com.ecommerce.cart_service.exception.GlobalExceptionHandler;
import com.ecommerce.cart_service.model.Cart;
import com.ecommerce.cart_service.model.CartItem;
import com.ecommerce.cart_service.service.CartService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import static org.mockito.Mockito.when;

@WebFluxTest(CartController.class)
@AutoConfigureWebTestClient
@Import(GlobalExceptionHandler.class)
@TestPropertySource(properties = "spring.security.oauth2.resourceserver.jwt.issuer-uri=")
class CartControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private CartService cartService;

    // -------------------------------------------------------------------------
    // GET /api/cart/{userId}
    // -------------------------------------------------------------------------

    @Test
    @WithMockUser(username = "user-1")
    void getCart_returns200() {
        Cart cart = new Cart("user-1");
        cart.getItems().add(new CartItem("prod-1", 2));

        when(cartService.getCart("user-1")).thenReturn(Mono.just(cart));

        webTestClient.get().uri("/api/cart/user-1")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.userId").isEqualTo("user-1")
                .jsonPath("$.items[0].productId").isEqualTo("prod-1")
                .jsonPath("$.items[0].quantity").isEqualTo(2);
    }

    @Test
    void getCart_unauthenticated_returns401() {
        webTestClient.get().uri("/api/cart/user-1")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    @WithMockUser(username = "user-2")
    void getCart_differentUser_returns403() {
        webTestClient.get().uri("/api/cart/user-1")
                .exchange()
                .expectStatus().isForbidden();
    }

    // -------------------------------------------------------------------------
    // POST /api/cart/{userId}/items
    // -------------------------------------------------------------------------

    @Test
    @WithMockUser(username = "user-1")
    void addToCart_returns201() {
        CartItemRequest request = new CartItemRequest("prod-1", 3);

        Cart cart = new Cart("user-1");
        cart.getItems().add(new CartItem("prod-1", 3));

        when(cartService.addToCart("user-1", "prod-1", 3)).thenReturn(Mono.just(cart));

        webTestClient.post().uri("/api/cart/user-1/items")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.items[0].productId").isEqualTo("prod-1")
                .jsonPath("$.items[0].quantity").isEqualTo(3);
    }

    @Test
    @WithMockUser(username = "user-2")
    void addToCart_differentUser_returns403() {
        CartItemRequest request = new CartItemRequest("prod-1", 1);

        webTestClient.post().uri("/api/cart/user-1/items")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isForbidden();
    }

    // -------------------------------------------------------------------------
    // POST /api/cart/{userId}/items — validation → 400 ProblemDetail
    // -------------------------------------------------------------------------

    @Test
    @WithMockUser(username = "user-1")
    void addToCart_withBlankProductId_returnsProblemDetail() {
        CartItemRequest request = new CartItemRequest("", 1);

        webTestClient.post().uri("/api/cart/user-1/items")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_PROBLEM_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isBadRequest()
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.status").isEqualTo(400)
                .jsonPath("$.title").isEqualTo("Bad Request")
                .jsonPath("$.errors").isArray()
                .jsonPath("$.errors[0].field").isEqualTo("productId");
    }

    @Test
    @WithMockUser(username = "user-1")
    void addToCart_withZeroQuantity_returns400() {
        CartItemRequest request = new CartItemRequest("prod-1", 0);

        webTestClient.post().uri("/api/cart/user-1/items")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    @WithMockUser(username = "user-1")
    void addToCart_withNegativeQuantity_returns400() {
        CartItemRequest request = new CartItemRequest("prod-1", -5);

        webTestClient.post().uri("/api/cart/user-1/items")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isBadRequest();
    }

    // -------------------------------------------------------------------------
    // POST /api/cart/{userId}/items — product not found → 404 ProblemDetail
    // -------------------------------------------------------------------------

    @Test
    @WithMockUser(username = "user-1")
    void addToCart_productNotFound_returns404ProblemDetail() {
        CartItemRequest request = new CartItemRequest("nonexistent", 1);
        when(cartService.addToCart("user-1", "nonexistent", 1))
                .thenReturn(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found in Catalog")));

        webTestClient.post().uri("/api/cart/user-1/items")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_PROBLEM_JSON)
                .bodyValue(request)
                .exchange()
                .expectStatus().isNotFound()
                .expectHeader().contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody()
                .jsonPath("$.status").isEqualTo(404)
                .jsonPath("$.detail").isEqualTo("Product not found in Catalog");
    }

    // -------------------------------------------------------------------------
    // DELETE /api/cart/{userId}/items/{productId}
    // -------------------------------------------------------------------------

    @Test
    @WithMockUser(username = "user-1")
    void removeItem_returns200() {
        Cart cart = new Cart("user-1");

        when(cartService.removeItem("user-1", "prod-1")).thenReturn(Mono.just(cart));

        webTestClient.delete().uri("/api/cart/user-1/items/prod-1")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.userId").isEqualTo("user-1")
                .jsonPath("$.items").isEmpty();
    }

    @Test
    @WithMockUser(username = "user-2")
    void removeItem_differentUser_returns403() {
        webTestClient.delete().uri("/api/cart/user-1/items/prod-1")
                .exchange()
                .expectStatus().isForbidden();
    }

    // -------------------------------------------------------------------------
    // DELETE /api/cart/{userId}
    // -------------------------------------------------------------------------

    @Test
    @WithMockUser(username = "user-1")
    void clearCart_returns204() {
        when(cartService.clearCart("user-1")).thenReturn(Mono.empty());

        webTestClient.delete().uri("/api/cart/user-1")
                .exchange()
                .expectStatus().isNoContent();
    }

    @Test
    @WithMockUser(username = "user-2")
    void clearCart_differentUser_returns403() {
        webTestClient.delete().uri("/api/cart/user-1")
                .exchange()
                .expectStatus().isForbidden();
    }

    // -------------------------------------------------------------------------
    // PATCH /api/cart/{userId}/items/{productId}?quantity=N
    // -------------------------------------------------------------------------

    @Test
    @WithMockUser(username = "user-1")
    void updateQuantity_returns200() {
        Cart cart = new Cart("user-1");
        cart.getItems().add(new CartItem("prod-1", 10));

        when(cartService.updateQuantity("user-1", "prod-1", 10)).thenReturn(Mono.just(cart));

        webTestClient.patch().uri("/api/cart/user-1/items/prod-1?quantity=10")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.items[0].quantity").isEqualTo(10);
    }

    @Test
    @WithMockUser(username = "user-2")
    void updateQuantity_differentUser_returns403() {
        webTestClient.patch().uri("/api/cart/user-1/items/prod-1?quantity=10")
                .exchange()
                .expectStatus().isForbidden();
    }
}
