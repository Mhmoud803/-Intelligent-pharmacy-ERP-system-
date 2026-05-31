package com.erp.inventory.dto.forecast;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

public record ForecastReplenishRequest(
        @NotNull(message = "Product ID is required")
        @NotNull(message = "Product ID is required")
        UUID productId,

        @NotNull(message = "Suggested quantity is required")
        @Positive(message = "Suggested quantity must be positive")
        Integer suggestedQty,

        @NotNull(message = "Location ID is required")
        @NotNull(message = "Location ID is required")
        UUID locationId
) {
}
