package com.ecommerce.order_service.dto;

import java.math.BigDecimal;
import java.util.List;

public record OrderDetailResponse(
        Long orderId,
        String orderReference,
        String orderDate,
        String status,
        BigDecimal total,
        List<OrderItemDetailResponse> items
) {
}
