package com.ecommerce.order_service.service;

import com.ecommerce.order_service.dto.OrderRequest;
import com.ecommerce.order_service.model.Order;
import com.ecommerce.order_service.model.OrderItem;
import com.ecommerce.order_service.model.OrderStatus;
import com.ecommerce.order_service.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;

    public Long placeOrder(OrderRequest orderRequest) {
        Order order = Order.builder()
                .userId(orderRequest.userId())
                .status(OrderStatus.PENDING)
                .orderDate(LocalDateTime.now())
                .items(new ArrayList<>())
                .build();

        // Map DTO items to Entity items
        // In the future, this list will come from Redis, not the request body
        if (orderRequest.items() != null) {
            orderRequest.items().forEach(dtoItem -> {
                OrderItem item = new OrderItem();
                item.setProductId(dtoItem.productId());
                item.setQuantity(dtoItem.quantity());
                item.setPrice(dtoItem.price());
                order.addOrderItem(item);
            });
        }

        // Calculate total
        BigDecimal total = order.getItems().stream()
                .map(item -> item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        order.setTotal(total);

        // Save (Cascading will save the Items automatically)
        Order savedOrder = orderRepository.save(order);

        return savedOrder.getId();
    }

}
