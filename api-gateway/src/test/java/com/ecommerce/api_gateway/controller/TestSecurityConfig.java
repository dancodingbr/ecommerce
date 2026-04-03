package com.ecommerce.api_gateway.controller;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

/**
 * Minimal security configuration for GraphQL slice tests.
 * Creates its own ServerHttpSecurity instance (the slice does not auto-configure one)
 * and permits all requests so the test context starts without OAuth2 infrastructure.
 */
@TestConfiguration
class TestSecurityConfig {

    @Bean
    SecurityWebFilterChain testSecurityFilterChain() {
        ServerHttpSecurity http = ServerHttpSecurity.http();
        http.csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(ex -> ex.anyExchange().permitAll());
        return http.build();
    }
}
