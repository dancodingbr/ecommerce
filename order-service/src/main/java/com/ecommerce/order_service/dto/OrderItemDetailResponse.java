package com.ecommerce.order_service.dto;

import java.math.BigDecimal;

public record OrderItemDetailResponse(
        String productId,
        String productName,
        String imageUrl,
        BigDecimal price,
        Integer quantity
) {
}
