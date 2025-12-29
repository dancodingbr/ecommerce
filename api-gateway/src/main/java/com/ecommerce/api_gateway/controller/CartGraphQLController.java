package com.ecommerce.api_gateway.controller;

import com.ecommerce.api_gateway.dto.AddToCartInput;
import com.ecommerce.api_gateway.dto.CartResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.util.UriComponentsBuilder;
import reactor.core.publisher.Mono;

import java.net.URI;

@Controller
public class CartGraphQLController {

    private final WebClient webClient;

    @Value("${services.cart-service.uri}")
    private String cartServiceUri;

    public CartGraphQLController(WebClient.Builder builder) {
        this.webClient = builder.build();
    }

    @MutationMapping
    public Mono<CartResponse> addToCart(@Argument AddToCartInput input) {
        return webClient.post()
                .uri(cartServiceUri + "/" + input.userId() + "/items")
                .bodyValue(input) // Assuming input is a record/DTO matching the Cart Service expectations
                .retrieve()
                .bodyToMono(CartResponse.class);
    }

    @MutationMapping
    public Mono<CartResponse> updateQuantity(@Argument String userId, @Argument String productId, @Argument int quantity) {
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

    @MutationMapping
    public Mono<CartResponse> removeItem(@Argument String userId, @Argument String productId) {
        return webClient.delete()
                .uri(cartServiceUri + "/" + userId + "/items/" + productId)
                .retrieve()
                .bodyToMono(CartResponse.class);
    }

    @QueryMapping(name = "cart")
    public Mono<CartResponse> getCart(@Argument String userId) {
        return webClient.get()
                .uri(cartServiceUri + "/" + userId)
                .retrieve()
                .bodyToMono(CartResponse.class);
    }

}
