package com.ecommerce.cart_service.dto;

public record CartItemRequest(
        String productId,
        int quantity
) {
}
