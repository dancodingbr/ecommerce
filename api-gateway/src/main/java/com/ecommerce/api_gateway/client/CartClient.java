package com.ecommerce.api_gateway.client;

import com.ecommerce.api_gateway.dto.AddToCartInput;
import com.ecommerce.api_gateway.dto.CartResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.util.UriComponentsBuilder;
import reactor.core.publisher.Mono;

@Component
public class CartClient {

    private final WebClient webClient;

    @Value("${services.cart-service.uri}")
    private String cartServiceUri;

    public CartClient(WebClient.Builder builder) {
        this.webClient = builder.build();
    }

    public Mono<CartResponse> addToCart(AddToCartInput input) {
        return webClient.post()
                .uri(cartServiceUri + "/" + input.userId() + "/items")
                .bodyValue(input) // Assuming input is a record/DTO matching the Cart Service expectations
                .retrieve()
                .bodyToMono(CartResponse.class);
    }

    public Mono<CartResponse> updateQuantity(String userId, String productId, int quantity) {
        return webClient.patch()
                .uri(uriBuilder -> UriComponentsBuilder
                        .fromUriString(cartServiceUri)
                        .path("/{userId}/items/{productId}")
                        .queryParam("quantity", quantity)
                        .buildAndExpand(userId, productId)
                        .toUri())
                .retrieve()
                .bodyToMono(CartResponse.class);
    }

    public Mono<CartResponse> removeItem(String userId, String productId) {
        return webClient.delete()
                .uri(cartServiceUri + "/" + userId + "/items/" + productId)
                .retrieve()
                .bodyToMono(CartResponse.class);
    }

    public Mono<CartResponse> getCart(String userId) {
        return webClient.get()
                .uri(cartServiceUri + "/" + userId)
                .retrieve()
                .bodyToMono(CartResponse.class);
    }

}
