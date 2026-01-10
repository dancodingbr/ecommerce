package com.ecommerce.api_gateway.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RoutesConfig {

    @Bean
    public RouteLocator routes(RouteLocatorBuilder builder) {
        return builder.routes()
                // Dummy route
                .route("path_route", r -> r
                        .path("/get")
                        .uri("https://httpbin.org"))
                // Auth route
                .route("auth_route", r -> r
                        .path("/auth/**")
                        .uri("lb://AUTH-SERVICE")) // Sends /auth/login to AUTH-SERVICE. Ensure this matches spring.application.name (auth-service) in application.yaml
                // Products route
                .route("products_route", r -> r
                        .path("/api/products/**")
                        .uri("lb://PRODUCT-SERVICE"))
                // Cart route
                .route("cart_route", r -> r
                        .path("/api/cart/**")
                        .uri("lb://CART-SERVICE"))
                // Order route
                .route("order_route", r -> r
                        .path("/api/orders/**")
                        .filters(f -> f.tokenRelay())
                        .uri("lb://ORDER-SERVICE"))
                // Notification route
                .route("notification_route", r -> r
                        .path("/api/notification/**")
                        .uri("lb://NOTIFICATION-SERVICE"))
                .build();
    }

}
