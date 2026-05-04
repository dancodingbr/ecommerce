package com.ecommerce.api_gateway.client;

import com.ecommerce.api_gateway.dto.AddToCartInput;
import com.ecommerce.api_gateway.dto.CartResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.circuitbreaker.ReactiveCircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.ReactiveCircuitBreakerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;
import reactor.core.publisher.Mono;

@Component
public class CartClient {

    private final WebClient webClient;
    private final ReactiveCircuitBreaker circuitBreaker;

    @Value("${services.cart-service.uri}")
    private String cartServiceUri;

    @SuppressWarnings("rawtypes")
    public CartClient(WebClient.Builder builder, ReactiveCircuitBreakerFactory factory) {
        this.webClient = builder.build();
        this.circuitBreaker = factory.create("cart-service");
    }

    public Mono<CartResponse> addToCart(AddToCartInput input) {
        return jwt().flatMap(jwt ->
                webClient.post()
                        .uri(cartServiceUri + "/" + jwt.getSubject() + "/items")
                        .header("Authorization", "Bearer " + jwt.getTokenValue())
                        .bodyValue(input)
                        .retrieve()
                        .bodyToMono(CartResponse.class)
                        .transform(mono -> circuitBreaker.run(mono,
                                t -> Mono.error(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "cart-service unavailable")))));
    }

    public Mono<CartResponse> updateQuantity(String productId, int quantity) {
        return jwt().flatMap(jwt ->
                webClient.patch()
                        .uri(uriBuilder -> UriComponentsBuilder
                                .fromUriString(cartServiceUri)
                                .path("/{userId}/items/{productId}")
                                .queryParam("quantity", quantity)
                                .buildAndExpand(jwt.getSubject(), productId)
                                .toUri())
                        .header("Authorization", "Bearer " + jwt.getTokenValue())
                        .retrieve()
                        .bodyToMono(CartResponse.class)
                        .transform(mono -> circuitBreaker.run(mono,
                                t -> Mono.error(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "cart-service unavailable")))));
    }

    public Mono<CartResponse> removeItem(String productId) {
        return jwt().flatMap(jwt ->
                webClient.delete()
                        .uri(cartServiceUri + "/" + jwt.getSubject() + "/items/" + productId)
                        .header("Authorization", "Bearer " + jwt.getTokenValue())
                        .retrieve()
                        .bodyToMono(CartResponse.class)
                        .transform(mono -> circuitBreaker.run(mono,
                                t -> Mono.error(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "cart-service unavailable")))));
    }

    public Mono<CartResponse> getCart() {
        return jwt().flatMap(jwt ->
                webClient.get()
                        .uri(cartServiceUri + "/" + jwt.getSubject())
                        .header("Authorization", "Bearer " + jwt.getTokenValue())
                        .retrieve()
                        .bodyToMono(CartResponse.class)
                        .transform(mono -> circuitBreaker.run(mono,
                                t -> Mono.error(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "cart-service unavailable")))));
    }

    private Mono<Jwt> jwt() {
        return ReactiveSecurityContextHolder.getContext()
                .map(ctx -> ctx.getAuthentication().getCredentials())
                .cast(Jwt.class);
    }
}
