package com.ecommerce.api_gateway.client;

import com.ecommerce.api_gateway.dto.CheckoutInput;
import com.ecommerce.api_gateway.dto.OrderDetailResponse;
import com.ecommerce.api_gateway.dto.OrderResponse;
import com.ecommerce.api_gateway.dto.OrderSummaryResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.circuitbreaker.ReactiveCircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.ReactiveCircuitBreakerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

@Component
public class OrderClient {

    private final WebClient webClient;
    private final ReactiveCircuitBreaker circuitBreaker;

    @Value("${services.order-service.uri}")
    private String orderServiceUri;

    @SuppressWarnings("rawtypes")
    public OrderClient(WebClient.Builder builder, ReactiveCircuitBreakerFactory factory) {
        this.webClient = builder.build();
        this.circuitBreaker = factory.create("order-service");
    }

    public Mono<OrderResponse> checkout(CheckoutInput input) {
        return ReactiveSecurityContextHolder.getContext()
                .map(ctx -> ctx.getAuthentication().getCredentials())
                .cast(Jwt.class)
                .flatMap(jwt ->
                        webClient.post()
                                .uri(orderServiceUri)
                                .header("Authorization", "Bearer " + jwt.getTokenValue())
                                .bodyValue(input)
                                .retrieve()
                                .bodyToMono(OrderResponse.class)
                                .transform(mono -> circuitBreaker.run(mono,
                                        t -> Mono.error(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "order-service unavailable"))))
                );
    }

    public Mono<List<OrderSummaryResponse>> getMyOrders() {
        return ReactiveSecurityContextHolder.getContext()
                .map(ctx -> ctx.getAuthentication().getCredentials())
                .cast(Jwt.class)
                .flatMap(jwt ->
                        webClient.get()
                                .uri(orderServiceUri + "/my")
                                .header("Authorization", "Bearer " + jwt.getTokenValue())
                                .retrieve()
                                .bodyToFlux(OrderSummaryResponse.class)
                                .transform(flux -> circuitBreaker.run(flux,
                                        t -> Flux.error(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "order-service unavailable"))))
                                .collectList()
                );
    }

    public Mono<OrderDetailResponse> getOrderDetail(Long orderId) {
        return ReactiveSecurityContextHolder.getContext()
                .map(ctx -> ctx.getAuthentication().getCredentials())
                .cast(Jwt.class)
                .flatMap(jwt ->
                        webClient.get()
                                .uri(orderServiceUri + "/" + orderId)
                                .header("Authorization", "Bearer " + jwt.getTokenValue())
                                .retrieve()
                                .bodyToMono(OrderDetailResponse.class)
                                .transform(mono -> circuitBreaker.run(mono,
                                        t -> Mono.error(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "order-service unavailable"))))
                );
    }
}
