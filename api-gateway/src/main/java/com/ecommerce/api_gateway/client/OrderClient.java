package com.ecommerce.api_gateway.client;

import com.ecommerce.api_gateway.dto.CheckoutInput;
import com.ecommerce.api_gateway.dto.OrderDetailResponse;
import com.ecommerce.api_gateway.dto.OrderResponse;
import com.ecommerce.api_gateway.dto.OrderSummaryResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.List;

@Component
public class OrderClient {

    private final WebClient webClient;

    @Value("${services.order-service.uri}")
    private String orderServiceUri;

    public OrderClient(WebClient.Builder builder) {
        this.webClient = builder.build();
    }

    public Mono<OrderResponse> checkout(CheckoutInput input) {
        return org.springframework.security.core.context.ReactiveSecurityContextHolder.getContext()
                .map(ctx -> ctx.getAuthentication().getCredentials())
                .cast(org.springframework.security.oauth2.jwt.Jwt.class)
                .flatMap(jwt -> {
                    return webClient
                            .post()
                            .uri(orderServiceUri) // http://localhost:8085/api/orders
                            .header("Authorization", "Bearer " + jwt.getTokenValue()) // MANUALLY ATTACH TOKEN
                            .bodyValue(input)
                            .retrieve()
                            .bodyToMono(OrderResponse.class);
                });
    }

    public Mono<List<OrderSummaryResponse>> getMyOrders() {
        return org.springframework.security.core.context.ReactiveSecurityContextHolder.getContext()
                .map(ctx -> ctx.getAuthentication().getCredentials())
                .cast(org.springframework.security.oauth2.jwt.Jwt.class)
                .flatMap(jwt ->
                        webClient.get()
                                .uri(orderServiceUri + "/my")
                                .header("Authorization", "Bearer " + jwt.getTokenValue())
                                .retrieve()
                                .bodyToFlux(OrderSummaryResponse.class)
                                .collectList()
                );
    }

    public Mono<OrderDetailResponse> getOrderDetail(Long orderId) {
        return org.springframework.security.core.context.ReactiveSecurityContextHolder.getContext()
                .map(ctx -> ctx.getAuthentication().getCredentials())
                .cast(org.springframework.security.oauth2.jwt.Jwt.class)
                .flatMap(jwt ->
                        webClient.get()
                                .uri(orderServiceUri + "/" + orderId)
                                .header("Authorization", "Bearer " + jwt.getTokenValue())
                                .retrieve()
                                .bodyToMono(OrderDetailResponse.class)
                );
    }
}
