package com.ecommerce.api_gateway.controller;

import com.ecommerce.api_gateway.client.OrderClient;
import com.ecommerce.api_gateway.client.ProductClient;
import com.ecommerce.api_gateway.dto.CheckoutInput;
import com.ecommerce.api_gateway.dto.OrderDetailResponse;
import com.ecommerce.api_gateway.dto.OrderLineItemResponse;
import com.ecommerce.api_gateway.dto.OrderResponse;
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
import reactor.core.publisher.Mono;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@GraphQlTest(OrderGraphQLController.class)
@Import({TestSecurityConfig.class, OrderGraphQLControllerTest.ValidatorConfig.class})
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
                    checkout(input: { userId: "user1", idempotencyKey: "idem-key-test" }) {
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

    // -------------------------------------------------------------------------
    // checkout — validation
    // -------------------------------------------------------------------------

    @Test
    void checkout_withBlankUserId_returnsValidationError() {
        OrderResponse response = new OrderResponse(42L, "ORD-REF-001", "customer@example.com");
        when(orderClient.checkout(any(CheckoutInput.class))).thenReturn(Mono.just(response));

        graphQlTester.document("""
                mutation {
                    checkout(input: { userId: "", idempotencyKey: "idem-key-test" }) {
                        orderReference
                    }
                }
                """)
                .execute()
                .errors()
                .satisfy(errors -> assertThat(errors).isNotEmpty());
    }

    @Test
    void checkout_mutation_unauthenticated_returnsNull() {
        // OrderClient.checkout() reads the JWT from ReactiveSecurityContextHolder.
        // When the security context holds no authentication (unauthenticated request),
        // the reactive chain completes empty, which GraphQL resolves as null data.
        when(orderClient.checkout(any(CheckoutInput.class))).thenReturn(Mono.empty());

        graphQlTester.document("""
                mutation {
                    checkout(input: { userId: "user1", idempotencyKey: "idem-key-test" }) {
                        orderReference
                    }
                }
                """)
                .execute()
                .path("checkout")
                .valueIsNull();
    }

    @Test
    void orderDetail_query_resolvesProductNameAndImageUrl() {
        // productName/imageUrl are null — gateway must call ProductClient
        OrderLineItemResponse item = new OrderLineItemResponse("prod-1", null, null, 9.99, 2);
        OrderDetailResponse detail = new OrderDetailResponse(
                1L, "ORD-2026-0000001", "2026-04-07T10:00:00", "DELIVERED", 19.98, List.of(item));

        when(orderClient.getOrderDetail(1L)).thenReturn(Mono.just(detail));
        when(productClient.getProductName("prod-1")).thenReturn(Mono.just("Widget"));
        when(productClient.getImageUrl("prod-1")).thenReturn(Mono.just("https://example.com/widget.jpg"));

        graphQlTester.document("""
                query {
                    orderDetail(orderId: "1") {
                        orderId
                        orderReference
                        items {
                            productId
                            productName
                            imageUrl
                            quantity
                        }
                    }
                }
                """)
                .execute()
                .path("orderDetail.orderReference").entity(String.class).isEqualTo("ORD-2026-0000001")
                .path("orderDetail.items[0].productName").entity(String.class).isEqualTo("Widget")
                .path("orderDetail.items[0].imageUrl").entity(String.class).isEqualTo("https://example.com/widget.jpg");
    }

    @Test
    void orderDetail_query_usesSnapshotWhenProductNamePresent() {
        // productName/imageUrl already snapshotted — ProductClient should NOT be called
        OrderLineItemResponse item = new OrderLineItemResponse("prod-1", "Snapshotted Widget", "https://cdn/img.jpg", 9.99, 1);
        OrderDetailResponse detail = new OrderDetailResponse(
                3L, "ORD-2026-0000003", "2026-04-07T10:00:00", "DELIVERED", 9.99, List.of(item));

        when(orderClient.getOrderDetail(3L)).thenReturn(Mono.just(detail));

        graphQlTester.document("""
                query {
                    orderDetail(orderId: "3") {
                        items {
                            productName
                            imageUrl
                        }
                    }
                }
                """)
                .execute()
                .path("orderDetail.items[0].productName").entity(String.class).isEqualTo("Snapshotted Widget")
                .path("orderDetail.items[0].imageUrl").entity(String.class).isEqualTo("https://cdn/img.jpg");
    }

    @Test
    void orderDetail_query_productNotFound_returnsNullFieldsWithoutError() {
        OrderLineItemResponse item = new OrderLineItemResponse("prod-deleted", null, null, 9.99, 1);
        OrderDetailResponse detail = new OrderDetailResponse(
                2L, "ORD-2026-0000002", "2026-04-07T10:00:00", "DELIVERED", 9.99, List.of(item));

        when(orderClient.getOrderDetail(2L)).thenReturn(Mono.just(detail));
        when(productClient.getProductName(anyString())).thenReturn(Mono.empty());
        when(productClient.getImageUrl(anyString())).thenReturn(Mono.empty());

        graphQlTester.document("""
                query {
                    orderDetail(orderId: "2") {
                        items {
                            productId
                            productName
                            imageUrl
                        }
                    }
                }
                """)
                .execute()
                .errors().satisfy(errors -> {
                    assert errors.isEmpty() : "Expected no GraphQL errors when product is not found";
                })
                .path("orderDetail.items[0].productName").valueIsNull()
                .path("orderDetail.items[0].imageUrl").valueIsNull();
    }

    @TestConfiguration
    static class ValidatorConfig {
        @Bean
        LocalValidatorFactoryBean validator() {
            return new LocalValidatorFactoryBean();
        }
    }
}
