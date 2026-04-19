package com.ecommerce.api_gateway.client;

import com.ecommerce.api_gateway.dto.ProductResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.circuitbreaker.ReactiveCircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.ReactiveCircuitBreakerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

@Component
public class ProductClient {

    private final WebClient webClient;
    private final ReactiveCircuitBreaker circuitBreaker;

    @Value("${services.product-service.uri}")
    private String productServiceUri;

    @SuppressWarnings("rawtypes")
    public ProductClient(WebClient.Builder builder, ReactiveCircuitBreakerFactory factory) {
        this.webClient = builder.build();
        this.circuitBreaker = factory.create("product-service");
    }

    public Mono<ProductResponse> getProductById(String id) {
        return webClient.get()
                .uri(productServiceUri + "/{id}", id)
                .retrieve()
                .bodyToMono(ProductResponse.class)
                .transform(mono -> circuitBreaker.run(mono,
                        t -> Mono.error(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "product-service unavailable"))));
    }

    public Flux<ProductResponse> getAllProducts() {
        return webClient.get()
                .uri(productServiceUri)
                .retrieve()
                .bodyToFlux(ProductResponse.class)
                .transform(flux -> circuitBreaker.run(flux,
                        t -> Flux.error(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "product-service unavailable"))));
    }

    public Flux<ProductResponse> getProductsByIds(List<String> ids) {
        String uri = UriComponentsBuilder.fromUriString(productServiceUri + "/batch")
                .queryParam("ids", ids)
                .toUriString();
        return webClient.get()
                .uri(uri)
                .retrieve()
                .bodyToFlux(ProductResponse.class)
                .transform(flux -> circuitBreaker.run(flux,
                        t -> Flux.error(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "product-service unavailable"))));
    }

    public Mono<String> getProductName(String id) {
        return webClient.get()
                .uri(productServiceUri + "/{id}", id)
                .retrieve()
                .bodyToMono(ProductResponse.class)
                .transform(circuitBreaker::run)
                .map(ProductResponse::name)
                .onErrorResume(e -> Mono.empty());
    }

    public Mono<Double> getPrice(String id) {
        return webClient.get()
                .uri(productServiceUri + "/{id}", id)
                .retrieve()
                .bodyToMono(ProductResponse.class)
                .transform(circuitBreaker::run)
                .map(ProductResponse::price)
                .onErrorResume(e -> Mono.empty());
    }

    public Mono<String> getImageUrl(String id) {
        return webClient.get()
                .uri(productServiceUri + "/{id}", id)
                .retrieve()
                .bodyToMono(ProductResponse.class)
                .transform(circuitBreaker::run)
                .map(ProductResponse::imageUrl)
                .onErrorResume(e -> Mono.empty());
    }
}
