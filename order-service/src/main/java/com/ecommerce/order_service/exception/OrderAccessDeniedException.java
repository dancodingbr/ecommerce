package com.ecommerce.order_service.exception;

public class OrderAccessDeniedException extends RuntimeException {
    public OrderAccessDeniedException(Long orderId) {
        super("Access denied for order: " + orderId);
    }
}
