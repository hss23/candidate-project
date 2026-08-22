package com.example.inventorymngt.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record PlaceOrderRequest(

        @NotNull(message = "userId is required")
        Long userId,

        @NotNull(message = "productId is required")
        Long productId,

        @NotNull(message = "quantity is required")
        @Min(value = 1, message = "quantity must be at least 1")
        @Max(value = 999, message = "quantity must not exceed 999")
        Integer quantity) {
}
