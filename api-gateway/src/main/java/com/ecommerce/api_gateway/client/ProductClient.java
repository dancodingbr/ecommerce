package com.ecommerce.api_gateway.client;

import com.ecommerce.api_gateway.dto.Product;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;

@Component
public class ProductClient {

    private final WebClient webClient;

    @Value("${services.product-service.uri}")
    private String productServiceUri;

    public ProductClient(WebClient.Builder builder) {
        // Configure the base URL for the Product Service
        this.webClient = builder.build();
    }

    public Flux<Product> getAllProducts() {
        return webClient.get()
                .uri(productServiceUri) // The PUBLIC endpoint
                .retrieve()
                .bodyToFlux(Product.class);
    }
}
