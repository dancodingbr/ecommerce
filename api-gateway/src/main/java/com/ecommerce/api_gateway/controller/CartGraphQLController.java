package com.ecommerce.api_gateway.controller;

import com.ecommerce.api_gateway.client.CartClient;
import com.ecommerce.api_gateway.client.ProductClient;
import com.ecommerce.api_gateway.dto.AddToCartInput;
import com.ecommerce.api_gateway.dto.CartItemResponse;
import com.ecommerce.api_gateway.dto.CartResponse;
import com.ecommerce.api_gateway.dto.ProductResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

@Controller
@RequiredArgsConstructor
public class CartGraphQLController {

    private final CartClient cartClient;

    private final ProductClient productClient;

    @MutationMapping
    public Mono<CartResponse> addToCart(@Valid @Argument AddToCartInput input) {
        return cartClient.addToCart(input);
    }

    @MutationMapping
    public Mono<CartResponse> updateQuantity(@Argument String userId, @Argument String productId, @Argument int quantity) {
        return cartClient.updateQuantity(userId, productId, quantity);
    }

    @MutationMapping
    public Mono<CartResponse> removeItem(@Argument String userId, @Argument String productId) {
        return cartClient.removeItem(userId, productId);
    }

    @QueryMapping(name = "cart")
    public Mono<CartResponse> getCart(@Argument String userId) {
        return cartClient.getCart(userId);
    }

    @SchemaMapping(typeName = "CartItem", field = "productName")
    public Mono<String> getProductName(CartItemResponse item) {
        return productClient.getProductName(item.productId());
    }

    @SchemaMapping(typeName = "CartItem", field = "price")
    public Mono<Double> getPrice(CartItemResponse item) {
        return productClient.getPrice(item.productId());
    }

    @SchemaMapping(typeName = "CartItem", field = "imageUrl")
    public Mono<String> getImageUrl(CartItemResponse item) {
        return productClient.getImageUrl(item.productId());
    }

    @SchemaMapping(typeName = "Cart", field = "totalPrice")
    public Mono<Double> getTotalPrice(CartResponse cart) {
        if (cart.items() == null || cart.items().isEmpty()) {
            return Mono.just(0.0);
        }

        List<String> ids = cart.items().stream()
                .map(CartItemResponse::productId)
                .toList();

        return productClient.getProductsByIds(ids)
                .collectMap(ProductResponse::id)
                .map(productsById -> cart.items().stream()
                        .mapToDouble(item -> {
                            ProductResponse p = productsById.get(item.productId());
                            return p != null ? p.price().doubleValue() * item.quantity() : 0.0;
                        })
                        .sum());
    }

}
