package com.ecommerce.order_service.dto;

import java.math.BigDecimal;

public record OrderItemDetailResponse(
        String productId,
        BigDecimal price,
        Integer quantity
) {
}
