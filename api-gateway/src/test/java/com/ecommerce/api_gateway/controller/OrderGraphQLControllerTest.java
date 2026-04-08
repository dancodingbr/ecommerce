package com.ecommerce.api_gateway.controller;

import com.ecommerce.api_gateway.client.OrderClient;
import com.ecommerce.api_gateway.client.ProductClient;
import com.ecommerce.api_gateway.dto.CheckoutInput;
import com.ecommerce.api_gateway.dto.OrderResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.graphql.test.autoconfigure.GraphQlTest;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import reactor.core.publisher.Mono;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@GraphQlTest(OrderGraphQLController.class)
@Import(TestSecurityConfig.class)
class OrderGraphQLControllerTest {

    @Autowired
    GraphQlTester graphQlTester;

    @MockitoBean
    OrderClient orderClient;

    @MockitoBean
    ProductClient productClient;

    @Test
    void checkout_mutation_success() {
        OrderResponse response = new OrderResponse(42L, "ORD-REF-001", "customer@example.com");
        when(orderClient.checkout(any(CheckoutInput.class))).thenReturn(Mono.just(response));

        graphQlTester.document("""
                mutation {
                    checkout(input: { userId: "user1" }) {
                        orderId
                        orderReference
                        userEmail
                    }
                }
                """)
                .execute()
                .path("checkout.orderReference").entity(String.class).isEqualTo("ORD-REF-001")
                .path("checkout.userEmail").entity(String.class).isEqualTo("customer@example.com");
    }

    @Test
    void checkout_mutation_unauthenticated_returnsNull() {
        // OrderClient.checkout() reads the JWT from ReactiveSecurityContextHolder.
        // When the security context holds no authentication (unauthenticated request),
        // the reactive chain completes empty, which GraphQL resolves as null data.
        when(orderClient.checkout(any(CheckoutInput.class))).thenReturn(Mono.empty());

        graphQlTester.document("""
                mutation {
                    checkout(input: { userId: "user1" }) {
                        orderReference
                    }
                }
                """)
                .execute()
                .path("checkout")
                .valueIsNull();
    }
}
