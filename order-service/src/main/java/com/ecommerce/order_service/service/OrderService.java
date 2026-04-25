package com.ecommerce.order_service.service;

import com.ecommerce.order_service.client.CartClient;
import com.ecommerce.order_service.client.ProductClient;
import com.ecommerce.order_service.dto.CartItemResponse;
import com.ecommerce.order_service.dto.CartResponse;
import com.ecommerce.order_service.dto.OrderDetailResponse;
import com.ecommerce.order_service.dto.OrderItemDetailResponse;
import com.ecommerce.order_service.dto.OrderResponse;
import com.ecommerce.order_service.dto.OrderSummaryResponse;
import com.ecommerce.order_service.dto.ProductResponse;
import com.ecommerce.order_service.event.OrderPlacedEvent;
import com.ecommerce.order_service.exception.BusinessException;
import com.ecommerce.order_service.exception.OrderAccessDeniedException;
import com.ecommerce.order_service.exception.OrderNotFoundException;
import com.ecommerce.order_service.model.Order;
import com.ecommerce.order_service.model.OrderItem;
import com.ecommerce.order_service.model.OrderStatus;
import com.ecommerce.order_service.publisher.OrderProducer;
import com.ecommerce.order_service.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final CartClient cartClient;
    private final ProductClient productClient;
    private final OrderProducer orderProducer;

    @Transactional
    public OrderResponse placeOrder(String userId, String userEmail, String idempotencyKey) {
        // Idempotency check: return existing order if this key was already processed
        var existing = orderRepository.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            Order existingOrder = existing.get();
            String ref = buildOrderReference(existingOrder);
            log.info("Duplicate checkout request detected for idempotency key: {}", idempotencyKey);
            return new OrderResponse(existingOrder.getId(), ref, userEmail);
        }

        // 1. Retrieve cart items from Cart Service
        CartResponse cart = cartClient.getCartByUserId(userId);

        if (cart == null || cart.items().isEmpty()) {
            throw new BusinessException("Cart is empty for user: " + userId);
        }

        // 2. Collect all unique Product IDs from the cart
        List<String> productIds = cart.items().stream()
                .map(CartItemResponse::productId)
                .distinct()
                .toList();

        // 3. Batch: Single network call to fetch all product details
        List<ProductResponse> products = productClient.getProductsByIds(productIds);

        // 4. Create Maps for price, name and imageUrl lookup
        Map<String, BigDecimal> priceMap = products.stream()
                .collect(Collectors.toMap(ProductResponse::id, ProductResponse::price));
        Map<String, String> nameMap = products.stream()
                .collect(Collectors.toMap(ProductResponse::id, ProductResponse::name));
        Map<String, String> imageUrlMap = products.stream()
                .collect(Collectors.toMap(ProductResponse::id,
                        p -> p.imageUrl() != null ? p.imageUrl() : ""));

        // 5. Build Order and Items
        BigDecimal total = BigDecimal.ZERO;
        List<OrderItem> orderItems = new ArrayList<>();

        for (var cartItem : cart.items()) {
            BigDecimal price = priceMap.get(cartItem.productId());
            if (price == null) throw new BusinessException("Price invalid. Product ID: " + cartItem.productId());

            total = total.add(price.multiply(BigDecimal.valueOf(cartItem.quantity())));

            OrderItem orderItem = new OrderItem();
            orderItem.setProductId(cartItem.productId());
            orderItem.setProductName(nameMap.get(cartItem.productId()));
            orderItem.setImageUrl(imageUrlMap.get(cartItem.productId()));
            orderItem.setQuantity(cartItem.quantity());
            orderItem.setPrice(price);
            orderItems.add(orderItem);
        }

        // 6. Finalize and Save
        Order order = Order.builder()
                .userId(userId)
                .total(total)
                .status(OrderStatus.PENDING)
                .orderDate(LocalDateTime.now())
                .idempotencyKey(idempotencyKey)
                .items(new ArrayList<>())
                .build();
        orderItems.forEach(order::addOrderItem);

        // 7. Save — catch concurrent duplicate to handle race conditions
        Order savedOrder;
        try {
            savedOrder = orderRepository.save(order);
        } catch (DataIntegrityViolationException e) {
            // Another concurrent request already created an order with this key; return that one
            return orderRepository.findByIdempotencyKey(idempotencyKey)
                    .map(o -> new OrderResponse(o.getId(), buildOrderReference(o), userEmail))
                    .orElseThrow(() -> e);
        }

        // 8. Trigger "Clear Cart" in Cart Service
        try {
            cartClient.clearCart(userId);
        } catch (Exception e) {
            log.warn("Failed to clear cart for user {}: {}", userId, e.getMessage());
        }

        String orderReference = buildOrderReference(savedOrder);

        // 9. Publish event to RabbitMQ for Notification Service
        orderProducer.sendOrderConfirmation(new OrderPlacedEvent(orderReference, userEmail));

        return new OrderResponse(savedOrder.getId(), orderReference, userEmail);
    }

    public List<OrderSummaryResponse> getOrdersByUserId(String userId) {
        return orderRepository.findByUserIdOrderByOrderDateDesc(userId).stream()
                .map(order -> new OrderSummaryResponse(
                        order.getId(),
                        buildOrderReference(order),
                        order.getOrderDate().toString(),
                        "DELIVERED"
                ))
                .toList();
    }

    public OrderDetailResponse getOrderDetail(Long orderId, String userId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));

        if (!order.getUserId().equals(userId)) {
            throw new OrderAccessDeniedException(orderId);
        }

        List<OrderItemDetailResponse> items = order.getItems().stream()
                .map(item -> new OrderItemDetailResponse(
                        item.getProductId(), item.getProductName(), item.getImageUrl(),
                        item.getPrice(), item.getQuantity()))
                .toList();

        return new OrderDetailResponse(
                order.getId(),
                buildOrderReference(order),
                order.getOrderDate().toString(),
                "DELIVERED",
                order.getTotal(),
                items
        );
    }

    private String buildOrderReference(Order order) {
        return "ORD-" + order.getOrderDate().getYear() + "-" + String.format("%07d", order.getId());
    }
}
