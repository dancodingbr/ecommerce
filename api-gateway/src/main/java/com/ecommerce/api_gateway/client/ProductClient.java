package com.ecommerce.api_gateway.client;

import com.ecommerce.api_gateway.dto.ProductResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import org.springframework.web.util.UriComponentsBuilder;

import java.util.List;

@Component
public class ProductClient {

    private final WebClient webClient;

    @Value("${services.product-service.uri}")
    private String productServiceUri;

    public ProductClient(WebClient.Builder builder) {
        // Configure the base URL for the Product Service
        this.webClient = builder.build();
    }

    public Mono<ProductResponse> getProductById(String id) {
        return webClient.get()
                .uri(productServiceUri + "/{id}", id)
                .retrieve()
                .bodyToMono(ProductResponse.class); // Use Mono when expect exactly one result
    }

    /**
     * Note:
     *
     * This method fetches data from an external service asynchronously without blocking
     * the execution thread.
     *
     * A Flux represents a stream of 0 to N elements. Unlike a standard List<Product>,
     * which waits for the entire list to be ready, a Flux emits each product
     * as it becomes available.
     */
    public Flux<ProductResponse> getAllProducts() {
        return webClient.get()
                .uri(productServiceUri) // The PUBLIC endpoint
                .retrieve()
                .bodyToFlux(ProductResponse.class);
    }

    public Flux<ProductResponse> getProductsByIds(List<String> ids) {
        String uri = UriComponentsBuilder.fromUriString(productServiceUri + "/batch")
                .queryParam("ids", ids)
                .toUriString();
        return webClient.get()
                .uri(uri)
                .retrieve()
                .bodyToFlux(ProductResponse.class);
    }

    public Mono<String> getProductName(String id) {
        return webClient.get()
                .uri(productServiceUri + "/{id}", id)
                .retrieve()
                .bodyToMono(ProductResponse.class)
                .map(ProductResponse::name)
                .onErrorResume(e -> Mono.empty());
    }

    public Mono<Double> getPrice(String id) {
        return webClient.get()
                .uri(productServiceUri + "/{id}", id)
                .retrieve()
                .bodyToMono(ProductResponse.class)
                .map(ProductResponse::price)
                .onErrorResume(e -> Mono.empty());
    }

    public Mono<String> getImageUrl(String id) {
        return webClient.get()
                .uri(productServiceUri + "/{id}", id)
                .retrieve()
                .bodyToMono(ProductResponse.class)
                .map(ProductResponse::imageUrl)
                .onErrorResume(e -> Mono.empty());
    }

}
