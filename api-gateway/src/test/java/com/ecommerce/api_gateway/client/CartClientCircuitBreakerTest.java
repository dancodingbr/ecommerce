package com.ecommerce.api_gateway.client;

import com.ecommerce.api_gateway.dto.AddToCartInput;
import com.ecommerce.api_gateway.dto.CartResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.client.circuitbreaker.ReactiveCircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.ReactiveCircuitBreakerFactory;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CartClientCircuitBreakerTest {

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

    private CartClient cartClient;
    private SecurityContext securityContext;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        when(builder.build()).thenReturn(webClient);
        when(factory.create("cart-service")).thenReturn(circuitBreaker);
        cartClient = new CartClient(builder, factory);
        ReflectionTestUtils.setField(cartClient, "cartServiceUri",
                "http://cart-service:8084/api/cart");

        Jwt mockJwt = Jwt.withTokenValue("mock-token")
                .header("alg", "RS256")
                .subject("user-1")
                .build();
        JwtAuthenticationToken auth = new JwtAuthenticationToken(mockJwt);
        securityContext = new SecurityContextImpl(auth);
    }

    @SuppressWarnings("unchecked")
    @Test
    void getCart_whenCircuitOpen_propagatesError() {
        when(webClient.get()).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.uri(anyString())).thenReturn(requestHeadersSpec);
        when(requestHeadersSpec.header(anyString(), anyString())).thenReturn(requestHeadersSpec);
        when(requestHeadersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.bodyToMono(CartResponse.class)).thenReturn(Mono.empty());
        when(circuitBreaker.run(any(Mono.class), any()))
                .thenReturn(Mono.error(new RuntimeException("circuit open")));

        StepVerifier.create(cartClient.getCart()
                        .contextWrite(ReactiveSecurityContextHolder.withSecurityContext(
                                Mono.just(securityContext))))
                .expectError()
                .verify();
    }

    @SuppressWarnings("unchecked")
    @Test
    void addToCart_whenCircuitOpen_propagatesError() {
        when(webClient.post()).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.uri(anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.header(anyString(), anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.bodyValue(any())).thenReturn(requestHeadersSpec);
        when(requestHeadersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.bodyToMono(CartResponse.class)).thenReturn(Mono.empty());
        when(circuitBreaker.run(any(Mono.class), any()))
                .thenReturn(Mono.error(new RuntimeException("circuit open")));

        AddToCartInput input = new AddToCartInput("prod-1", 2);
        StepVerifier.create(cartClient.addToCart(input)
                        .contextWrite(ReactiveSecurityContextHolder.withSecurityContext(
                                Mono.just(securityContext))))
                .expectError()
                .verify();
    }

    @SuppressWarnings("unchecked")
    @Test
    void getCart_whenServiceResponds_returnsCart() {
        CartResponse cartResponse = new CartResponse("user-1", List.of(), java.math.BigDecimal.ZERO);
        when(webClient.get()).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.uri(anyString())).thenReturn(requestHeadersSpec);
        when(requestHeadersSpec.header(anyString(), anyString())).thenReturn(requestHeadersSpec);
        when(requestHeadersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.bodyToMono(CartResponse.class)).thenReturn(Mono.just(cartResponse));
        when(circuitBreaker.run(any(Mono.class), any())).thenAnswer(inv -> inv.getArgument(0));

        StepVerifier.create(cartClient.getCart()
                        .contextWrite(ReactiveSecurityContextHolder.withSecurityContext(
                                Mono.just(securityContext))))
                .expectNext(cartResponse)
                .verifyComplete();
    }
}
