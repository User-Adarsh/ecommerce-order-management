package com.ecommerce.inventoryservice.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record BatchReleaseRequest(

        @NotNull(message = "Order ID is required")
        @Positive(message = "Order ID must be positive")
        Long orderId,

        @NotEmpty(message = "Product IDs are required")
        @Size(max = 50, message = "Maximum 50 products allowed")
        List<@NotNull @Positive Long> productIds

) {
}