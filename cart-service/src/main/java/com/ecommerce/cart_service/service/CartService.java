package com.ecommerce.cart_service.service;

import com.ecommerce.cart_service.dto.ProductResponse;
import com.ecommerce.cart_service.model.Cart;
import com.ecommerce.cart_service.model.CartItem;
import com.ecommerce.cart_service.repository.CartRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.circuitbreaker.CircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.util.Optional;

@Service
public class CartService {

    private final CartRepository cartRepository;
    private final WebClient webClient;
    private final CircuitBreaker productCircuitBreaker;

    @Value("${services.product-service.uri}")
    private String productServiceUri;

    @SuppressWarnings("rawtypes")
    public CartService(CartRepository cartRepository, WebClient webClient, CircuitBreakerFactory cbFactory) {
        this.cartRepository = cartRepository;
        this.webClient = webClient;
        this.productCircuitBreaker = cbFactory.create("product-service");
    }

    public Cart getCart(String userId) {
        return cartRepository.findById(userId)
                .orElse(new Cart(userId));
    }

    public Cart addToCart(String userId, String productId, int quantity) {
        // 1. Validate Product Exists — wrapped in circuit breaker
        ProductResponse product = productCircuitBreaker.run(
                () -> webClient.get()
                        .uri(productServiceUri + "/{id}", productId)
                        .retrieve()
                        .onStatus(status -> status.isError(), response ->
                                Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found in Catalog")))
                        .bodyToMono(ProductResponse.class)
                        .block(),
                throwable -> {
                    throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Product service unavailable");
                }
        );

        // 2. Map and Save
        Cart cart = getCart(userId);

        Optional<CartItem> existingItem = cart.getItems().stream()
                .filter(item -> item.getProductId().equals(product.id()))
                .findFirst();

        if (existingItem.isPresent()) {
            existingItem.get().setQuantity(existingItem.get().getQuantity() + quantity);
        } else {
            CartItem newItem = new CartItem(product.id(), quantity);
            cart.getItems().add(newItem);
        }

        return cartRepository.save(cart);
    }

    public Cart removeItem(String userId, String productId) {
        Cart cart = getCart(userId);
        cart.getItems().removeIf(item -> item.getProductId().equals(productId));
        return cartRepository.save(cart);
    }

    public Cart updateQuantity(String userId, String productId, int quantity) {
        Cart cart = getCart(userId);
        cart.getItems().stream()
                .filter(item -> item.getProductId().equals(productId))
                .findFirst()
                .ifPresent(item -> item.setQuantity(quantity));
        return cartRepository.save(cart);
    }

    public void clearCart(String userId) {
        cartRepository.deleteById(userId);
    }
}
