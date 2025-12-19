package com.ecommerce.api_gateway.controller;

import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;
import reactor.core.publisher.Mono;
import java.util.List;
import java.util.Map;

@Controller
public class GraphqlAggregatorController {

    @QueryMapping
    public Mono<Map<String, Object>> userDashboard() {
        // In the future, this method will use WebClient to call
        // Auth-Service and Product-Service in parallel.

        return Mono.just(Map.of(
                "user", Map.of(
                        "id", "user-123",
                        "username", "testuser",
                        "email", "test@example.com"
                ),
                "featuredProducts", List.of(
                        Map.of("id", "p1", "name", "Laptop", "price", 999.99),
                        Map.of("id", "p2", "name", "Mouse", "price", 25.50)
                )
        ));
    }
}
