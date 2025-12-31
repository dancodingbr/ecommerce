package com.ecommerce.order_service.dto;

import java.math.BigDecimal;

public record OrderItemRequest(
        String productId,
        Integer quantity,
        BigDecimal price
) { }
