package com.ecommerce.api_gateway.controller;

import com.ecommerce.api_gateway.client.OrderClient;
import com.ecommerce.api_gateway.dto.CheckoutInput;
import com.ecommerce.api_gateway.dto.OrderResponse;
import com.ecommerce.api_gateway.dto.OrderSummaryResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;
import reactor.core.publisher.Mono;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class OrderGraphQLController {

    private final OrderClient orderClient;

    @MutationMapping
    public Mono<OrderResponse> checkout(@Argument CheckoutInput input) {
        return orderClient.checkout(input);
    }

    @QueryMapping
    public Mono<List<OrderSummaryResponse>> myOrders() {
        return orderClient.getMyOrders();
    }

}
