package com.ecommerce.cart_service.service;

import com.ecommerce.cart_service.dto.ProductResponse;
import com.ecommerce.cart_service.model.Cart;
import com.ecommerce.cart_service.model.CartItem;
import com.ecommerce.cart_service.repository.CartRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.client.circuitbreaker.ReactiveCircuitBreaker;
import org.springframework.cloud.client.circuitbreaker.ReactiveCircuitBreakerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CartServiceTest {

    @Mock
    private CartRepository cartRepository;

    @Mock
    private WebClient webClient;

    @Mock @SuppressWarnings("rawtypes")
    private ReactiveCircuitBreakerFactory cbFactory;

    @Mock
    private ReactiveCircuitBreaker productCb;

    @Mock @SuppressWarnings("rawtypes")
    private WebClient.RequestHeadersUriSpec requestHeadersUriSpec;

    @Mock @SuppressWarnings("rawtypes")
    private WebClient.RequestHeadersSpec requestHeadersSpec;

    @Mock
    private WebClient.ResponseSpec responseSpec;

    private CartService cartService;

    @BeforeEach
    void setUp() {
        when(cbFactory.create("product-service")).thenReturn(productCb);
        cartService = new CartService(cartRepository, webClient, cbFactory);
    }

    // -------------------------------------------------------------------------
    // getCart
    // -------------------------------------------------------------------------

    @Test
    void getCart_existingCart_returnsCart() {
        Cart existingCart = new Cart("user-1");
        existingCart.getItems().add(new CartItem("prod-1", 2));

        when(cartRepository.findById("user-1")).thenReturn(Optional.of(existingCart));

        StepVerifier.create(cartService.getCart("user-1"))
                .assertNext(result -> {
                    assertThat(result).isSameAs(existingCart);
                    assertThat(result.getItems()).hasSize(1);
                })
                .verifyComplete();

        verify(cartRepository).findById("user-1");
    }

    @Test
    void getCart_nonExistent_returnsEmptyCart() {
        when(cartRepository.findById("user-99")).thenReturn(Optional.empty());

        StepVerifier.create(cartService.getCart("user-99"))
                .assertNext(result -> {
                    assertThat(result.getUserId()).isEqualTo("user-99");
                    assertThat(result.getItems()).isEmpty();
                })
                .verifyComplete();

        verify(cartRepository).findById("user-99");
    }

    // -------------------------------------------------------------------------
    // addToCart
    // -------------------------------------------------------------------------

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Test
    void addToCart_newItem_addsToCart() {
        ProductResponse mockProduct = new ProductResponse("prod-1", "Widget", new BigDecimal("9.99"));

        when(webClient.get()).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.uri(anyString(), anyString())).thenReturn(requestHeadersSpec);
        when(requestHeadersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.onStatus(any(), any())).thenReturn(responseSpec);
        when(responseSpec.bodyToMono(ProductResponse.class)).thenReturn(Mono.just(mockProduct));
        doAnswer(inv -> inv.getArgument(0)).when(productCb).run(any(Mono.class), any(java.util.function.Function.class));

        when(cartRepository.findById("user-1")).thenReturn(Optional.empty());

        Cart savedCart = new Cart("user-1");
        savedCart.getItems().add(new CartItem("prod-1", 3));
        when(cartRepository.save(any(Cart.class))).thenReturn(savedCart);

        StepVerifier.create(cartService.addToCart("user-1", "prod-1", 3))
                .assertNext(result -> {
                    assertThat(result.getItems()).hasSize(1);
                    assertThat(result.getItems().get(0).getProductId()).isEqualTo("prod-1");
                    assertThat(result.getItems().get(0).getQuantity()).isEqualTo(3);
                })
                .verifyComplete();

        verify(cartRepository).save(any(Cart.class));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Test
    void addToCart_existingItem_incrementsQuantity() {
        ProductResponse mockProduct = new ProductResponse("prod-1", "Widget", new BigDecimal("9.99"));

        when(webClient.get()).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.uri(anyString(), anyString())).thenReturn(requestHeadersSpec);
        when(requestHeadersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.onStatus(any(), any())).thenReturn(responseSpec);
        when(responseSpec.bodyToMono(ProductResponse.class)).thenReturn(Mono.just(mockProduct));
        doAnswer(inv -> inv.getArgument(0)).when(productCb).run(any(Mono.class), any(java.util.function.Function.class));

        Cart existingCart = new Cart("user-1");
        existingCart.getItems().add(new CartItem("prod-1", 2));
        when(cartRepository.findById("user-1")).thenReturn(Optional.of(existingCart));

        Cart savedCart = new Cart("user-1");
        savedCart.getItems().add(new CartItem("prod-1", 5));
        when(cartRepository.save(any(Cart.class))).thenReturn(savedCart);

        StepVerifier.create(cartService.addToCart("user-1", "prod-1", 3))
                .assertNext(result -> {
                    assertThat(result.getItems()).hasSize(1);
                    assertThat(result.getItems().get(0).getQuantity()).isEqualTo(5);
                })
                .verifyComplete();

        verify(cartRepository).save(argThat(cart ->
                cart.getItems().get(0).getQuantity() == 5
        ));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Test
    void addToCart_whenProductServiceUnavailable_throwsServiceUnavailable() {
        when(webClient.get()).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.uri(anyString(), anyString())).thenReturn(requestHeadersSpec);
        when(requestHeadersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.onStatus(any(), any())).thenReturn(responseSpec);
        when(responseSpec.bodyToMono(ProductResponse.class)).thenReturn(Mono.never());
        doReturn(Mono.error(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Product service unavailable")))
                .when(productCb).run(any(Mono.class), any(java.util.function.Function.class));

        StepVerifier.create(cartService.addToCart("user-1", "prod-1", 1))
                .expectErrorSatisfies(ex -> {
                    assertThat(ex).isInstanceOf(ResponseStatusException.class);
                    assertThat(((ResponseStatusException) ex).getStatusCode())
                            .isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
                })
                .verify();
    }

    // -------------------------------------------------------------------------
    // removeItem
    // -------------------------------------------------------------------------

    @Test
    void removeItem_success() {
        Cart cart = new Cart("user-1");
        cart.getItems().add(new CartItem("prod-1", 2));
        cart.getItems().add(new CartItem("prod-2", 1));

        when(cartRepository.findById("user-1")).thenReturn(Optional.of(cart));

        Cart savedCart = new Cart("user-1");
        savedCart.getItems().add(new CartItem("prod-2", 1));
        when(cartRepository.save(any(Cart.class))).thenReturn(savedCart);

        StepVerifier.create(cartService.removeItem("user-1", "prod-1"))
                .assertNext(result -> {
                    assertThat(result.getItems()).hasSize(1);
                    assertThat(result.getItems().get(0).getProductId()).isEqualTo("prod-2");
                })
                .verifyComplete();

        verify(cartRepository).save(argThat(c ->
                c.getItems().stream().noneMatch(i -> i.getProductId().equals("prod-1"))
        ));
    }

    // -------------------------------------------------------------------------
    // updateQuantity
    // -------------------------------------------------------------------------

    @Test
    void updateQuantity_success() {
        Cart cart = new Cart("user-1");
        cart.getItems().add(new CartItem("prod-1", 2));

        when(cartRepository.findById("user-1")).thenReturn(Optional.of(cart));

        Cart savedCart = new Cart("user-1");
        savedCart.getItems().add(new CartItem("prod-1", 10));
        when(cartRepository.save(any(Cart.class))).thenReturn(savedCart);

        StepVerifier.create(cartService.updateQuantity("user-1", "prod-1", 10))
                .assertNext(result ->
                        assertThat(result.getItems().get(0).getQuantity()).isEqualTo(10)
                )
                .verifyComplete();

        verify(cartRepository).save(argThat(c ->
                c.getItems().get(0).getQuantity() == 10
        ));
    }

    // -------------------------------------------------------------------------
    // clearCart
    // -------------------------------------------------------------------------

    @Test
    void clearCart_success() {
        doNothing().when(cartRepository).deleteById("user-1");

        StepVerifier.create(cartService.clearCart("user-1"))
                .verifyComplete();

        verify(cartRepository).deleteById("user-1");
    }
}
