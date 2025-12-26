package com.ecommerce.api_gateway.controller;

import com.ecommerce.api_gateway.client.ProductClient;
import com.ecommerce.api_gateway.dto.Product;
import lombok.RequiredArgsConstructor;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;
import reactor.core.publisher.Flux;

@Controller
@RequiredArgsConstructor
public class ProductGraphQLController {

    private final ProductClient productClient;

    @QueryMapping // Must match the field name 'products' in schema.graphqls
    public Flux<Product> products() {
        return productClient.getAllProducts();
    }
}
