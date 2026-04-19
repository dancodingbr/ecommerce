package com.ecommerce.api_gateway.client;

import com.ecommerce.api_gateway.dto.ProductResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.client.circuitbreaker.ReactiveCircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.ReactiveCircuitBreakerFactory;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductClientCircuitBreakerTest {

    @Mock @SuppressWarnings("rawtypes")
    private ReactiveCircuitBreakerFactory factory;

    @Mock
    private ReactiveCircuitBreaker circuitBreaker;

    @Mock
    private WebClient.Builder builder;

    @Mock
    private WebClient webClient;

    @Mock @SuppressWarnings("rawtypes")
    private WebClient.RequestHeadersUriSpec uriSpec;

    @Mock @SuppressWarnings("rawtypes")
    private WebClient.RequestHeadersSpec headersSpec;

    @Mock
    private WebClient.ResponseSpec responseSpec;

    private ProductClient productClient;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        when(builder.build()).thenReturn(webClient);
        when(factory.create("product-service")).thenReturn(circuitBreaker);
        productClient = new ProductClient(builder, factory);
        ReflectionTestUtils.setField(productClient, "productServiceUri",
                "http://product-service:8083/api/products");

        when(webClient.get()).thenReturn(uriSpec);
        when(uriSpec.uri(anyString(), anyString())).thenReturn(headersSpec);
        when(headersSpec.retrieve()).thenReturn(responseSpec);
    }

    @SuppressWarnings("unchecked")
    @Test
    void getProductById_whenCircuitOpen_propagatesError() {
        when(responseSpec.bodyToMono(ProductResponse.class)).thenReturn(Mono.empty());
        when(circuitBreaker.run(any(Mono.class), any()))
                .thenReturn(Mono.error(new RuntimeException("circuit open")));

        StepVerifier.create(productClient.getProductById("prod-1"))
                .expectError()
                .verify();
    }

    @SuppressWarnings("unchecked")
    @Test
    void getProductById_whenServiceResponds_returnsMappedResult() {
        ProductResponse product = new ProductResponse(
                "prod-1", "Widget", "Desc", 9.99, 10, "Cat", "img.jpg");
        when(responseSpec.bodyToMono(ProductResponse.class)).thenReturn(Mono.just(product));
        when(circuitBreaker.run(any(Mono.class), any())).thenAnswer(inv -> inv.getArgument(0));

        StepVerifier.create(productClient.getProductById("prod-1"))
                .expectNext(product)
                .verifyComplete();
    }

    @SuppressWarnings("unchecked")
    @Test
    void getProductName_whenCircuitOpen_returnsEmpty() {
        when(responseSpec.bodyToMono(ProductResponse.class)).thenReturn(Mono.empty());
        when(circuitBreaker.run(any(Mono.class)))
                .thenReturn(Mono.error(new RuntimeException("circuit open")));

        StepVerifier.create(productClient.getProductName("prod-1"))
                .verifyComplete();
    }

    @SuppressWarnings("unchecked")
    @Test
    void getPrice_whenCircuitOpen_returnsEmpty() {
        when(responseSpec.bodyToMono(ProductResponse.class)).thenReturn(Mono.empty());
        when(circuitBreaker.run(any(Mono.class)))
                .thenReturn(Mono.error(new RuntimeException("circuit open")));

        StepVerifier.create(productClient.getPrice("prod-1"))
                .verifyComplete();
    }

    @SuppressWarnings("unchecked")
    @Test
    void getImageUrl_whenCircuitOpen_returnsEmpty() {
        when(responseSpec.bodyToMono(ProductResponse.class)).thenReturn(Mono.empty());
        when(circuitBreaker.run(any(Mono.class)))
                .thenReturn(Mono.error(new RuntimeException("circuit open")));

        StepVerifier.create(productClient.getImageUrl("prod-1"))
                .verifyComplete();
    }
}
