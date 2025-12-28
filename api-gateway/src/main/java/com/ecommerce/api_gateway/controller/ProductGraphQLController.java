package com.ecommerce.api_gateway.controller;

import com.ecommerce.api_gateway.client.ProductClient;
import com.ecommerce.api_gateway.dto.ProductResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Controller
@RequiredArgsConstructor
public class ProductGraphQLController {

    private final ProductClient productClient;

    @QueryMapping // Must match the field name 'productById' in schema.graphqls file
    public Mono<ProductResponse> productById(@Argument String id) {
        return productClient.getProductById(id);
    }

    @QueryMapping // Must match the field name 'products' in schema.graphqls file
    public Flux<ProductResponse> products() {
        return productClient.getAllProducts();
    }
}
