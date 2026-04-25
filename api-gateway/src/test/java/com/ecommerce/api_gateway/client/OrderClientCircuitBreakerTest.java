package com.ecommerce.api_gateway.client;

import com.ecommerce.api_gateway.dto.CheckoutInput;
import com.ecommerce.api_gateway.dto.OrderResponse;
import com.ecommerce.api_gateway.dto.OrderSummaryResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.client.circuitbreaker.ReactiveCircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.ReactiveCircuitBreakerFactory;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderClientCircuitBreakerTest {

    @Mock @SuppressWarnings("rawtypes")
    private ReactiveCircuitBreakerFactory factory;

    @Mock
    private ReactiveCircuitBreaker circuitBreaker;

    @Mock
    private WebClient.Builder builder;

    @Mock
    private WebClient webClient;

    @Mock @SuppressWarnings("rawtypes")
    private WebClient.RequestHeadersUriSpec requestHeadersUriSpec;

    @Mock @SuppressWarnings("rawtypes")
    private WebClient.RequestHeadersSpec requestHeadersSpec;

    @Mock
    private WebClient.RequestBodyUriSpec requestBodyUriSpec;

    @Mock
    private WebClient.RequestBodySpec requestBodySpec;

    @Mock
    private WebClient.ResponseSpec responseSpec;

    private OrderClient orderClient;
    private Jwt mockJwt;

    @BeforeEach
    void setUp() {
        when(builder.build()).thenReturn(webClient);
        when(factory.create("order-service")).thenReturn(circuitBreaker);
        orderClient = new OrderClient(builder, factory);
        ReflectionTestUtils.setField(orderClient, "orderServiceUri",
                "http://order-service:8085/api/orders");

        mockJwt = mock(Jwt.class);
        when(mockJwt.getTokenValue()).thenReturn("test-token");
    }

    private Mono<org.springframework.security.core.context.SecurityContext> securityContext() {
        JwtAuthenticationToken authentication = new JwtAuthenticationToken(mockJwt);
        return Mono.just(new SecurityContextImpl(authentication));
    }

    @SuppressWarnings("unchecked")
    @Test
    void checkout_whenCircuitOpen_propagatesError() {
        when(webClient.post()).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.uri(anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.header(anyString(), anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.bodyValue(any())).thenReturn(requestHeadersSpec);
        when(requestHeadersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.bodyToMono(OrderResponse.class)).thenReturn(Mono.empty());
        when(circuitBreaker.run(any(Mono.class), any()))
                .thenReturn(Mono.error(new RuntimeException("circuit open")));

        CheckoutInput input = new CheckoutInput("user-1", "idem-key-test");
        StepVerifier.create(
                orderClient.checkout(input)
                        .contextWrite(ReactiveSecurityContextHolder.withSecurityContext(securityContext()))
        )
                .expectError()
                .verify();
    }

    @SuppressWarnings("unchecked")
    @Test
    void getMyOrders_whenCircuitOpen_propagatesError() {
        when(webClient.get()).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.uri(anyString())).thenReturn(requestHeadersSpec);
        when(requestHeadersSpec.header(anyString(), anyString())).thenReturn(requestHeadersSpec);
        when(requestHeadersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.bodyToFlux(OrderSummaryResponse.class)).thenReturn(Flux.empty());
        when(circuitBreaker.run(any(Flux.class), any()))
                .thenReturn(Flux.error(new RuntimeException("circuit open")));

        StepVerifier.create(
                orderClient.getMyOrders()
                        .contextWrite(ReactiveSecurityContextHolder.withSecurityContext(securityContext()))
        )
                .expectError()
                .verify();
    }
}
