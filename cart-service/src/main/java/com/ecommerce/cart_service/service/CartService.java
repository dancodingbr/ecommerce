package com.ecommerce.cart_service.service;

import com.ecommerce.cart_service.dto.ProductResponse;
import com.ecommerce.cart_service.model.Cart;
import com.ecommerce.cart_service.model.CartItem;
import com.ecommerce.cart_service.repository.CartRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.circuitbreaker.ReactiveCircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.ReactiveCircuitBreakerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

@Service
public class CartService {

    private final CartRepository cartRepository;
    private final WebClient webClient;
    private final ReactiveCircuitBreaker productCircuitBreaker;

    @Value("${services.product-service.uri}")
    private String productServiceUri;

    @SuppressWarnings("rawtypes")
    public CartService(CartRepository cartRepository, WebClient webClient, ReactiveCircuitBreakerFactory cbFactory) {
        this.cartRepository = cartRepository;
        this.webClient = webClient;
        this.productCircuitBreaker = cbFactory.create("product-service");
    }

    public Mono<Cart> getCart(String userId) {
        return Mono.fromCallable(() -> cartRepository.findById(userId).orElse(new Cart(userId)))
                .subscribeOn(Schedulers.boundedElastic());
    }

    public Mono<Cart> addToCart(String userId, String productId, int quantity) {
        Mono<ProductResponse> productMono = webClient.get()
                .uri(productServiceUri + "/{id}", productId)
                .retrieve()
                .onStatus(status -> status.isError(), response ->
                        Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found in Catalog")))
                .bodyToMono(ProductResponse.class);

        return productCircuitBreaker.run(productMono,
                        t -> Mono.error(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Product service unavailable")))
                .flatMap(product -> Mono.fromCallable(() -> {
                    Cart cart = cartRepository.findById(userId).orElse(new Cart(userId));
                    cart.getItems().stream()
                            .filter(item -> item.getProductId().equals(product.id()))
                            .findFirst()
                            .ifPresentOrElse(
                                    existing -> existing.setQuantity(existing.getQuantity() + quantity),
                                    () -> cart.getItems().add(new CartItem(product.id(), quantity))
                            );
                    return cartRepository.save(cart);
                }).subscribeOn(Schedulers.boundedElastic()));
    }

    public Mono<Cart> removeItem(String userId, String productId) {
        return Mono.fromCallable(() -> {
            Cart cart = cartRepository.findById(userId).orElse(new Cart(userId));
            cart.getItems().removeIf(item -> item.getProductId().equals(productId));
            return cartRepository.save(cart);
        }).subscribeOn(Schedulers.boundedElastic());
    }

    public Mono<Cart> updateQuantity(String userId, String productId, int quantity) {
        return Mono.fromCallable(() -> {
            Cart cart = cartRepository.findById(userId).orElse(new Cart(userId));
            cart.getItems().stream()
                    .filter(item -> item.getProductId().equals(productId))
                    .findFirst()
                    .ifPresent(item -> item.setQuantity(quantity));
            return cartRepository.save(cart);
        }).subscribeOn(Schedulers.boundedElastic());
    }

    public Mono<Void> clearCart(String userId) {
        return Mono.fromRunnable(() -> cartRepository.deleteById(userId))
                .subscribeOn(Schedulers.boundedElastic())
                .then();
    }
}
