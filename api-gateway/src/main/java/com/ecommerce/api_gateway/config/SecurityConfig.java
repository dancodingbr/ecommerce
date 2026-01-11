package com.ecommerce.api_gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain springSecurityFilterChain(ServerHttpSecurity http) {
        http
                .csrf(csrf -> csrf.disable()) // Disable CSRF for stateless APIs
                .cors(Customizer.withDefaults())
                .authorizeExchange(exchanges -> exchanges
                        // 1. Allow unauthenticated access to specific paths (e.g., login, register, static docs)
                        .pathMatchers(
                                "/auth/login",
                                "/auth/register",
                                "/auth/refresh",
                                "/graphiql/**",
                                "/graphql/**",
                                "/public/**",
                                "/actuator/**").permitAll()
                        .pathMatchers(HttpMethod.GET, "/api/products/**").permitAll()
                        .pathMatchers("/api/admin/**").hasRole("ADMIN")
                        // 1.1 Swagger UI and API Docs for the Gateway itself
                        .pathMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**", "/webjars/**").permitAll()
                        // 1.2 Microservices Services API Docs
                        .pathMatchers(
                                "/auth/v3/api-docs",
                                "/api/products/v3/api-docs",
                                "/api/cart/v3/api-docs",
                                "/api/order/v3/api-docs",
                                "/api/notification/v3/api-docs"
                        ).permitAll()

                        // 2. Require authentication for everything else (including our /get test route)
                        .anyExchange().authenticated())

                // 3. Enable OAuth2 Resource Server to validate JWTs
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(Customizer.withDefaults()));

        return http.build();
    }
}
