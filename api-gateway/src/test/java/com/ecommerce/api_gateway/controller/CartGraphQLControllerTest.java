package com.ecommerce.api_gateway.controller;

import com.ecommerce.api_gateway.client.CartClient;
import com.ecommerce.api_gateway.client.ProductClient;
import com.ecommerce.api_gateway.dto.AddToCartInput;
import com.ecommerce.api_gateway.dto.CartItemResponse;
import com.ecommerce.api_gateway.dto.CartResponse;
import com.ecommerce.api_gateway.dto.ProductResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.graphql.test.autoconfigure.GraphQlTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import static org.assertj.core.api.Assertions.assertThat;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@GraphQlTest(CartGraphQLController.class)
@Import({TestSecurityConfig.class, CartGraphQLControllerTest.ValidatorConfig.class})
class CartGraphQLControllerTest {

    @Autowired
    GraphQlTester graphQlTester;

    @MockitoBean
    CartClient cartClient;

    @MockitoBean
    ProductClient productClient;

    @Test
    void cart_query_returnsCartWithItems() {
        CartResponse cart = new CartResponse("user1", List.of(), BigDecimal.ZERO);
        when(cartClient.getCart("user1")).thenReturn(Mono.just(cart));

        graphQlTester.document("{ cart(userId: \"user1\") { userId } }")
                .execute()
                .path("cart.userId").entity(String.class).isEqualTo("user1");
    }

    @Test
    void addToCart_mutation_returnsUpdatedCart() {
        CartItemResponse item = new CartItemResponse("p1", "Product One", 1, BigDecimal.valueOf(10.0));
        CartResponse cart = new CartResponse("u1", List.of(item), BigDecimal.valueOf(10.0));

        when(cartClient.addToCart(any(AddToCartInput.class))).thenReturn(Mono.just(cart));

        graphQlTester.document("""
                mutation {
                    addToCart(input: { userId: "u1", productId: "p1", quantity: 1 }) {
                        userId
                    }
                }
                """)
                .execute()
                .path("addToCart.userId").entity(String.class).isEqualTo("u1");
    }

    @Test
    void removeItem_mutation_returnsCart() {
        CartResponse cart = new CartResponse("u1", List.of(), BigDecimal.ZERO);
        when(cartClient.removeItem("u1", "p1")).thenReturn(Mono.just(cart));

        graphQlTester.document("""
                mutation {
                    removeItem(userId: "u1", productId: "p1") {
                        userId
                    }
                }
                """)
                .execute()
                .path("removeItem.userId").entity(String.class).isEqualTo("u1");
    }

    // -------------------------------------------------------------------------
    // addToCart — validation
    // -------------------------------------------------------------------------

    @Test
    void addToCart_withBlankUserId_returnsValidationError() {
        CartResponse cart = new CartResponse("", List.of(), BigDecimal.ZERO);
        when(cartClient.addToCart(any(AddToCartInput.class))).thenReturn(Mono.just(cart));

        graphQlTester.document("""
                mutation {
                    addToCart(input: { userId: "", productId: "p1", quantity: 1 }) {
                        userId
                    }
                }
                """)
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());
    }

    @Test
    void addToCart_withBlankProductId_returnsValidationError() {
        CartResponse cart = new CartResponse("u1", List.of(), BigDecimal.ZERO);
        when(cartClient.addToCart(any(AddToCartInput.class))).thenReturn(Mono.just(cart));

        graphQlTester.document("""
                mutation {
                    addToCart(input: { userId: "u1", productId: "", quantity: 1 }) {
                        userId
                    }
                }
                """)
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());
    }

    @Test
    void addToCart_withZeroQuantity_returnsValidationError() {
        CartResponse cart = new CartResponse("u1", List.of(), BigDecimal.ZERO);
        when(cartClient.addToCart(any(AddToCartInput.class))).thenReturn(Mono.just(cart));

        graphQlTester.document("""
                mutation {
                    addToCart(input: { userId: "u1", productId: "p1", quantity: 0 }) {
                        userId
                    }
                }
                """)
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());
    }

    @Test
    void totalPrice_fieldResolver_computesTotalFromItems() {
        CartItemResponse item1 = new CartItemResponse("p1", "Product One", 2, null);
        CartItemResponse item2 = new CartItemResponse("p2", "Product Two", 3, null);
        CartResponse cart = new CartResponse("u1", List.of(item1, item2), null);

        when(cartClient.getCart("u1")).thenReturn(Mono.just(cart));

        // ProductClient.getProductsByIds is called once with all IDs (batch, no N+1)
        ProductResponse product1 = new ProductResponse("p1", "Product One", null, 5.0, 10, null, null);
        ProductResponse product2 = new ProductResponse("p2", "Product Two", null, 4.0, 5, null, null);
        when(productClient.getProductsByIds(List.of("p1", "p2"))).thenReturn(Flux.just(product1, product2));

        // getTotalPrice: item1 = 2 * 5.0 = 10.0, item2 = 3 * 4.0 = 12.0 → total = 22.0
        graphQlTester.document("{ cart(userId: \"u1\") { userId totalPrice } }")
                .execute()
                .path("cart.userId").entity(String.class).isEqualTo("u1")
                .path("cart.totalPrice").entity(Double.class).isEqualTo(22.0);
    }

    @TestConfiguration
    static class ValidatorConfig {
        @Bean
        LocalValidatorFactoryBean validator() {
            return new LocalValidatorFactoryBean();
        }
    }
}
