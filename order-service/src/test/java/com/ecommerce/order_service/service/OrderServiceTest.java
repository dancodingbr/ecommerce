package com.ecommerce.order_service.service;

import com.ecommerce.order_service.client.CartClient;
import com.ecommerce.order_service.client.ProductClient;
import com.ecommerce.order_service.dto.CartItemResponse;
import com.ecommerce.order_service.dto.CartResponse;
import com.ecommerce.order_service.dto.OrderDetailResponse;
import com.ecommerce.order_service.dto.OrderResponse;
import com.ecommerce.order_service.dto.OrderSummaryResponse;
import com.ecommerce.order_service.dto.ProductResponse;
import com.ecommerce.order_service.exception.BusinessException;
import com.ecommerce.order_service.exception.OrderAccessDeniedException;
import com.ecommerce.order_service.exception.OrderNotFoundException;
import com.ecommerce.order_service.model.Order;
import com.ecommerce.order_service.model.OrderItem;
import com.ecommerce.order_service.model.OrderStatus;
import com.ecommerce.order_service.publisher.OrderProducer;
import com.ecommerce.order_service.repository.OrderRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private CartClient cartClient;

    @Mock
    private ProductClient productClient;

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private OrderProducer orderProducer;

    @InjectMocks
    private OrderService orderService;

    // -----------------------------------------------------------------------
    // Test 1: happy path — cart has one item, product price found
    // -----------------------------------------------------------------------
    @Test
    void placeOrder_success() {
        String userId = "user-42";
        String userEmail = "buyer@example.com";
        String productId = "prod-1";
        String idempotencyKey = "idem-key-test";

        CartItemResponse cartItem = new CartItemResponse(productId, "Widget", 2, new BigDecimal("9.99"));
        CartResponse cart = new CartResponse(userId, List.of(cartItem), new BigDecimal("19.98"));

        ProductResponse product = new ProductResponse(
                productId, "Widget", "A fine widget",
                new BigDecimal("9.99"), 100, "Gadgets", "https://example.com/widget.jpg");

        when(orderRepository.findByIdempotencyKey(idempotencyKey)).thenReturn(Optional.empty());
        when(cartClient.getCartByUserId(userId)).thenReturn(cart);
        when(productClient.getProductsByIds(anyList())).thenReturn(List.of(product));

        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order o = invocation.getArgument(0);
            java.lang.reflect.Field idField = Order.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(o, 1L);
            return o;
        });

        OrderResponse response = orderService.placeOrder(userId, userEmail, idempotencyKey);

        assertThat(response.orderId()).isEqualTo(1L);
        assertThat(response.userEmail()).isEqualTo(userEmail);
        assertThat(response.orderReference()).isNotBlank();

        ArgumentCaptor<Order> orderCaptor = ArgumentCaptor.forClass(Order.class);
        verify(orderRepository).save(orderCaptor.capture());
        Order saved = orderCaptor.getValue();
        assertThat(saved.getUserId()).isEqualTo(userId);
        assertThat(saved.getStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(saved.getItems()).hasSize(1);
        assertThat(saved.getTotal()).isEqualByComparingTo(new BigDecimal("19.98"));
        assertThat(saved.getIdempotencyKey()).isEqualTo(idempotencyKey);
        assertThat(saved.getItems().get(0).getProductName()).isEqualTo("Widget");
        assertThat(saved.getItems().get(0).getImageUrl()).isEqualTo("https://example.com/widget.jpg");

        ArgumentCaptor<com.ecommerce.order_service.event.OrderPlacedEvent> eventCaptor =
                ArgumentCaptor.forClass(com.ecommerce.order_service.event.OrderPlacedEvent.class);
        verify(orderProducer).sendOrderConfirmation(eventCaptor.capture());
        assertThat(eventCaptor.getValue().email()).isEqualTo(userEmail);
        assertThat(eventCaptor.getValue().orderReference()).isEqualTo(response.orderReference());
    }

    // -----------------------------------------------------------------------
    // Test: duplicate idempotency key → returns existing order, no new save
    // -----------------------------------------------------------------------
    @Test
    void placeOrder_withExistingIdempotencyKey_returnsExistingOrder() {
        String userId = "user-42";
        String userEmail = "buyer@example.com";
        String idempotencyKey = "idem-key-duplicate";

        Order existingOrder = Order.builder()
                .id(7L)
                .userId(userId)
                .total(new BigDecimal("19.98"))
                .status(OrderStatus.PENDING)
                .orderDate(LocalDateTime.of(2026, 4, 1, 10, 0))
                .items(new java.util.ArrayList<>())
                .build();
        existingOrder.setIdempotencyKey(idempotencyKey);

        when(orderRepository.findByIdempotencyKey(idempotencyKey)).thenReturn(Optional.of(existingOrder));

        OrderResponse response = orderService.placeOrder(userId, userEmail, idempotencyKey);

        assertThat(response.orderId()).isEqualTo(7L);
        assertThat(response.orderReference()).isEqualTo("ORD-2026-0000007");
        assertThat(response.userEmail()).isEqualTo(userEmail);

        verify(orderRepository, never()).save(any());
        verify(cartClient, never()).getCartByUserId(anyString());
        verify(orderProducer, never()).sendOrderConfirmation(any());
    }

    // -----------------------------------------------------------------------
    // Test: concurrent duplicate (save throws DataIntegrityViolationException)
    //       → fetches existing order and returns it
    // -----------------------------------------------------------------------
    @Test
    void placeOrder_concurrentDuplicate_returnsExistingOrder() throws Exception {
        String userId = "user-42";
        String userEmail = "buyer@example.com";
        String productId = "prod-1";
        String idempotencyKey = "idem-key-concurrent";

        CartItemResponse cartItem = new CartItemResponse(productId, "Widget", 1, new BigDecimal("9.99"));
        CartResponse cart = new CartResponse(userId, List.of(cartItem), new BigDecimal("9.99"));
        ProductResponse product = new ProductResponse(
                productId, "Widget", "desc", new BigDecimal("9.99"), 10, "Cat", "http://img.jpg");

        Order existingOrder = Order.builder()
                .id(5L)
                .userId(userId)
                .total(new BigDecimal("9.99"))
                .status(OrderStatus.PENDING)
                .orderDate(LocalDateTime.of(2026, 4, 1, 10, 0))
                .items(new java.util.ArrayList<>())
                .build();
        existingOrder.setIdempotencyKey(idempotencyKey);

        // First check: key not found yet (concurrent race)
        // Second check (after save fails): finds the winner
        when(orderRepository.findByIdempotencyKey(idempotencyKey))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(existingOrder));

        when(cartClient.getCartByUserId(userId)).thenReturn(cart);
        when(productClient.getProductsByIds(anyList())).thenReturn(List.of(product));
        when(orderRepository.save(any(Order.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate key value: idempotency_key"));

        OrderResponse response = orderService.placeOrder(userId, userEmail, idempotencyKey);

        assertThat(response.orderId()).isEqualTo(5L);
        assertThat(response.orderReference()).isEqualTo("ORD-2026-0000005");
        assertThat(response.userEmail()).isEqualTo(userEmail);
    }

    // -----------------------------------------------------------------------
    // Test 2: empty cart items list → BusinessException
    // -----------------------------------------------------------------------
    @Test
    void placeOrder_emptyCart_throwsBusinessException() {
        String userId = "user-empty";
        CartResponse emptyCart = new CartResponse(userId, Collections.emptyList(), BigDecimal.ZERO);

        when(orderRepository.findByIdempotencyKey(anyString())).thenReturn(Optional.empty());
        when(cartClient.getCartByUserId(userId)).thenReturn(emptyCart);

        assertThatThrownBy(() -> orderService.placeOrder(userId, "any@example.com", "idem-key-empty"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Cart is empty");
    }

    // -----------------------------------------------------------------------
    // Test 3: null cart items → NullPointerException
    // -----------------------------------------------------------------------
    @Test
    void placeOrder_nullCartItems_throwsRuntimeException() {
        String userId = "user-null";
        CartResponse nullItemsCart = new CartResponse(userId, null, BigDecimal.ZERO);

        when(orderRepository.findByIdempotencyKey(anyString())).thenReturn(Optional.empty());
        when(cartClient.getCartByUserId(userId)).thenReturn(nullItemsCart);

        assertThatThrownBy(() -> orderService.placeOrder(userId, "any@example.com", "idem-key-null"))
                .isInstanceOf(NullPointerException.class);
    }

    // -----------------------------------------------------------------------
    // Test: getOrdersByUserId returns orders sorted by date desc
    // -----------------------------------------------------------------------
    @Test
    void getOrdersByUserId_returnsSummariesSortedByDateDesc() {
        String userId = "user-42";
        LocalDateTime newerDate = LocalDateTime.of(2026, 3, 10, 12, 0);
        LocalDateTime olderDate = LocalDateTime.of(2026, 1, 5, 9, 0);

        Order newer = Order.builder().id(2L).userId(userId).total(BigDecimal.TEN)
                .status(OrderStatus.PENDING).orderDate(newerDate).items(List.of()).build();
        Order older = Order.builder().id(1L).userId(userId).total(BigDecimal.ONE)
                .status(OrderStatus.PENDING).orderDate(olderDate).items(List.of()).build();

        when(orderRepository.findByUserIdOrderByOrderDateDesc(userId))
                .thenReturn(List.of(newer, older));

        List<OrderSummaryResponse> result = orderService.getOrdersByUserId(userId);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).orderId()).isEqualTo(2L);
        assertThat(result.get(0).orderReference()).isEqualTo("ORD-2026-0000002");
        assertThat(result.get(0).status()).isEqualTo("DELIVERED");
        assertThat(result.get(1).orderId()).isEqualTo(1L);
    }

    // -----------------------------------------------------------------------
    // Test: getOrdersByUserId returns empty list when user has no orders
    // -----------------------------------------------------------------------
    @Test
    void getOrdersByUserId_noOrders_returnsEmptyList() {
        when(orderRepository.findByUserIdOrderByOrderDateDesc(anyString()))
                .thenReturn(Collections.emptyList());

        List<OrderSummaryResponse> result = orderService.getOrdersByUserId("user-none");

        assertThat(result).isEmpty();
    }

    // -----------------------------------------------------------------------
    // Test 4: product not returned by ProductClient → BusinessException
    // -----------------------------------------------------------------------
    @Test
    void placeOrder_missingProductPrice_throwsBusinessException() {
        String userId = "user-99";
        String productId = "prod-missing";

        CartItemResponse cartItem = new CartItemResponse(productId, "Ghost Product", 1, new BigDecimal("5.00"));
        CartResponse cart = new CartResponse(userId, List.of(cartItem), new BigDecimal("5.00"));

        when(orderRepository.findByIdempotencyKey(anyString())).thenReturn(Optional.empty());
        when(cartClient.getCartByUserId(userId)).thenReturn(cart);
        when(productClient.getProductsByIds(anyList())).thenReturn(Collections.emptyList());

        assertThatThrownBy(() -> orderService.placeOrder(userId, "ghost@example.com", "idem-key-missing"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Price invalid");
    }

    // -----------------------------------------------------------------------
    // Test: getOrderDetail returns full order with items for the owner
    // -----------------------------------------------------------------------
    @Test
    void getOrderDetail_success_returnsMappedDetail() {
        String userId = "user-42";
        LocalDateTime date = LocalDateTime.of(2026, 4, 7, 10, 0);

        OrderItem item = new OrderItem();
        item.setProductId("prod-1");
        item.setProductName("Widget");
        item.setImageUrl("https://example.com/widget.jpg");
        item.setPrice(new BigDecimal("9.99"));
        item.setQuantity(2);

        Order order = Order.builder().id(1L).userId(userId).total(new BigDecimal("19.98"))
                .status(OrderStatus.PENDING).orderDate(date).items(new java.util.ArrayList<>()).build();
        order.addOrderItem(item);

        when(orderRepository.findById(1L)).thenReturn(java.util.Optional.of(order));

        OrderDetailResponse result = orderService.getOrderDetail(1L, userId);

        assertThat(result.orderId()).isEqualTo(1L);
        assertThat(result.orderReference()).isEqualTo("ORD-2026-0000001");
        assertThat(result.status()).isEqualTo("DELIVERED");
        assertThat(result.total()).isEqualByComparingTo(new BigDecimal("19.98"));
        assertThat(result.items()).hasSize(1);
        assertThat(result.items().get(0).productId()).isEqualTo("prod-1");
        assertThat(result.items().get(0).productName()).isEqualTo("Widget");
        assertThat(result.items().get(0).imageUrl()).isEqualTo("https://example.com/widget.jpg");
        assertThat(result.items().get(0).quantity()).isEqualTo(2);
    }

    // -----------------------------------------------------------------------
    // Test: getOrderDetail throws when order not found
    // -----------------------------------------------------------------------
    @Test
    void getOrderDetail_notFound_throwsOrderNotFoundException() {
        when(orderRepository.findById(999L)).thenReturn(java.util.Optional.empty());

        assertThatThrownBy(() -> orderService.getOrderDetail(999L, "user-42"))
                .isInstanceOf(OrderNotFoundException.class)
                .hasMessageContaining("Order not found");
    }

    // -----------------------------------------------------------------------
    // Test: getOrderDetail throws when order belongs to a different user
    // -----------------------------------------------------------------------
    @Test
    void getOrderDetail_wrongUser_throwsOrderAccessDeniedException() {
        Order order = Order.builder().id(1L).userId("user-other").total(BigDecimal.TEN)
                .status(OrderStatus.PENDING).orderDate(LocalDateTime.now()).items(new java.util.ArrayList<>()).build();

        when(orderRepository.findById(1L)).thenReturn(java.util.Optional.of(order));

        assertThatThrownBy(() -> orderService.getOrderDetail(1L, "user-42"))
                .isInstanceOf(OrderAccessDeniedException.class)
                .hasMessageContaining("Access denied");
    }

    // -----------------------------------------------------------------------
    // Test: cart-service unavailable → exception propagates
    // -----------------------------------------------------------------------
    @Test
    void placeOrder_whenCartServiceThrows_propagatesException() {
        when(orderRepository.findByIdempotencyKey(anyString())).thenReturn(Optional.empty());
        when(cartClient.getCartByUserId("user-down"))
                .thenThrow(new RuntimeException("cart-service unavailable"));

        assertThatThrownBy(() -> orderService.placeOrder("user-down", "any@example.com", "idem-key-down"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("cart-service unavailable");
    }

    // -----------------------------------------------------------------------
    // Test: clearCart fails after order saved → order still completes
    // -----------------------------------------------------------------------
    @Test
    void placeOrder_whenClearCartFails_orderIsStillCompleted() throws Exception {
        String userId = "user-clear-fails";
        String productId = "prod-1";

        CartItemResponse cartItem = new CartItemResponse(productId, "Widget", 2, new BigDecimal("9.99"));
        CartResponse cart = new CartResponse(userId, List.of(cartItem), new BigDecimal("19.98"));
        ProductResponse product = new ProductResponse(
                productId, "Widget", "desc", new BigDecimal("9.99"), 50, "Cat", "http://img.jpg");

        when(orderRepository.findByIdempotencyKey(anyString())).thenReturn(Optional.empty());
        when(cartClient.getCartByUserId(userId)).thenReturn(cart);
        when(productClient.getProductsByIds(anyList())).thenReturn(List.of(product));
        doThrow(new RuntimeException("cart-service unavailable")).when(cartClient).clearCart(userId);

        when(orderRepository.save(any(Order.class))).thenAnswer(invocation -> {
            Order o = invocation.getArgument(0);
            java.lang.reflect.Field idField = Order.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(o, 99L);
            return o;
        });

        OrderResponse response = orderService.placeOrder(userId, "user@example.com", "idem-key-clear-fails");

        assertThat(response).isNotNull();
        assertThat(response.orderId()).isEqualTo(99L);
        verify(orderRepository).save(any(Order.class));
        verify(orderProducer).sendOrderConfirmation(any());
    }
}
