package com.ecommerce.api_gateway.controller;

import com.ecommerce.api_gateway.client.OrderClient;
import com.ecommerce.api_gateway.client.ProductClient;
import com.ecommerce.api_gateway.dto.CheckoutInput;
import com.ecommerce.api_gateway.dto.OrderDetailResponse;
import com.ecommerce.api_gateway.dto.OrderLineItemResponse;
import com.ecommerce.api_gateway.dto.OrderResponse;
import com.ecommerce.api_gateway.dto.OrderSummaryResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;
import reactor.core.publisher.Mono;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class OrderGraphQLController {

    private final OrderClient orderClient;
    private final ProductClient productClient;

    @MutationMapping
    public Mono<OrderResponse> checkout(@Valid @Argument CheckoutInput input) {
        return orderClient.checkout(input);
    }

    @QueryMapping
    public Mono<List<OrderSummaryResponse>> myOrders() {
        return orderClient.getMyOrders();
    }

    @QueryMapping
    public Mono<OrderDetailResponse> orderDetail(@Argument Long orderId) {
        return orderClient.getOrderDetail(orderId);
    }

    @SchemaMapping(typeName = "OrderLineItem", field = "productName")
    public Mono<String> getProductName(OrderLineItemResponse item) {
        if (item.productName() != null && !item.productName().isBlank()) {
            return Mono.just(item.productName());
        }
        return productClient.getProductName(item.productId());
    }

    @SchemaMapping(typeName = "OrderLineItem", field = "imageUrl")
    public Mono<String> getImageUrl(OrderLineItemResponse item) {
        if (item.imageUrl() != null && !item.imageUrl().isBlank()) {
            return Mono.just(item.imageUrl());
        }
        return productClient.getImageUrl(item.productId());
    }

}
