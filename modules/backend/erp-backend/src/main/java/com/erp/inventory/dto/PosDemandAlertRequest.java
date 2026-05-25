package com.erp.inventory.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record PosDemandAlertRequest(
        @NotNull(message = "Product ID is required")
        Integer productId,

        @NotNull(message = "Missing quantity is required")
        @Positive(message = "Missing quantity must be positive")
        Integer missingQty
) {
}
