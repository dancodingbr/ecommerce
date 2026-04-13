package com.ecommerce.api_gateway.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.security.Principal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RateLimiterConfigTest {

    private RateLimiterConfig config;
    private KeyResolver keyResolver;

    @BeforeEach
    void setUp() {
        config = new RateLimiterConfig();
        keyResolver = config.keyResolver();
    }

    @Test
    void keyResolver_authenticatedRequest_returnsPrincipalName() {
        Principal principal = mock(Principal.class);
        when(principal.getName()).thenReturn("user-123");

        ServerWebExchange exchange = mock(ServerWebExchange.class);
        when(exchange.getPrincipal()).thenReturn(Mono.just(principal));

        StepVerifier.create(keyResolver.resolve(exchange))
                .expectNext("user-123")
                .verifyComplete();
    }

    @Test
    void keyResolver_unauthenticatedRequestWithRemoteAddress_returnsIp() throws Exception {
        InetSocketAddress address = new InetSocketAddress(InetAddress.getByName("192.168.1.42"), 12345);

        ServerHttpRequest request = mock(ServerHttpRequest.class);
        when(request.getRemoteAddress()).thenReturn(address);

        ServerWebExchange exchange = mock(ServerWebExchange.class);
        when(exchange.getPrincipal()).thenReturn(Mono.empty());
        when(exchange.getRequest()).thenReturn(request);

        StepVerifier.create(keyResolver.resolve(exchange))
                .expectNext("192.168.1.42")
                .verifyComplete();
    }

    @Test
    void keyResolver_unauthenticatedRequestWithNoRemoteAddress_returnsUnknown() {
        ServerHttpRequest request = mock(ServerHttpRequest.class);
        when(request.getRemoteAddress()).thenReturn(null);

        ServerWebExchange exchange = mock(ServerWebExchange.class);
        when(exchange.getPrincipal()).thenReturn(Mono.empty());
        when(exchange.getRequest()).thenReturn(request);

        StepVerifier.create(keyResolver.resolve(exchange))
                .expectNext("unknown")
                .verifyComplete();
    }

    @Test
    void authRateLimiter_isCreated() {
        assertThat(config.authRateLimiter()).isNotNull();
    }

    @Test
    void standardRateLimiter_isCreated() {
        assertThat(config.standardRateLimiter()).isNotNull();
    }
}
