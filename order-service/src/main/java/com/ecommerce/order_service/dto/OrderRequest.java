package com.ecommerce.order_service.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record OrderRequest(
        @NotNull(message = "Customer id is required")
        String userId,

        @NotEmpty(message = "Order must contain at least one item")
        @Valid // Ensures the items inside the list are also validated
        List<OrderItemRequest> items
) {
}
