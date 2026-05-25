package com.erp.inventory.dto.forecast;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ForecastReplenishRequest(
        @NotNull(message = "Product ID is required")
        Integer productId,

        @NotNull(message = "Suggested quantity is required")
        @Positive(message = "Suggested quantity must be positive")
        Integer suggestedQty,

        @NotNull(message = "Location ID is required")
        Integer locationId
) {
}
