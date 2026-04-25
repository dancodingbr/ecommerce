package com.ecommerce.order_service.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record OrderRequest(
        @NotNull(message = "Customer id is required")
        String userId,

        @Valid
        List<OrderItemRequest> items,

        @NotBlank(message = "Idempotency key is required")
        String idempotencyKey
) {
}
