package com.ecommerce.api_gateway.controller;

import com.ecommerce.api_gateway.client.ProductClient;
import com.ecommerce.api_gateway.dto.ProductResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.graphql.test.autoconfigure.GraphQlTest;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import static org.mockito.Mockito.when;

@GraphQlTest(ProductGraphQLController.class)
@Import(TestSecurityConfig.class)
class ProductGraphQLControllerTest {

    @Autowired
    GraphQlTester graphQlTester;

    @MockitoBean
    ProductClient productClient;

    @Test
    void products_query_returnsProductList() {
        ProductResponse product1 = new ProductResponse("1", "Widget A", "A fine widget", 9.99, 100, "Widgets", null);
        ProductResponse product2 = new ProductResponse("2", "Widget B", "Another widget", 19.99, 50, "Widgets", null);

        when(productClient.getAllProducts()).thenReturn(Flux.just(product1, product2));

        graphQlTester.document("{ products { id name } }")
                .execute()
                .path("products")
                .entityList(ProductResponse.class)
                .hasSize(2)
                .satisfies(list -> {
                    assert list.get(0).id().equals("1");
                    assert list.get(0).name().equals("Widget A");
                    assert list.get(1).id().equals("2");
                    assert list.get(1).name().equals("Widget B");
                });
    }

    @Test
    void productById_query_returnsProduct() {
        ProductResponse product = new ProductResponse("1", "Widget A", "A fine widget", 9.99, 100, "Widgets", null);

        when(productClient.getProductById("1")).thenReturn(Mono.just(product));

        graphQlTester.document("{ productById(id: \"1\") { id name } }")
                .execute()
                .path("productById.id").entity(String.class).isEqualTo("1")
                .path("productById.name").entity(String.class).isEqualTo("Widget A");
    }

    @Test
    void productById_notFound_returnsNull() {
        when(productClient.getProductById("999")).thenReturn(Mono.empty());

        graphQlTester.document("{ productById(id: \"999\") { id name } }")
                .execute()
                .path("productById")
                .valueIsNull();
    }
}
