package com.ecommerce.order_service.dto;

import java.math.BigDecimal;
import java.util.List;

public record CartResponse(
        String userId,
        List<CartItemResponse> items,
        BigDecimal totalPrice
) {
}
