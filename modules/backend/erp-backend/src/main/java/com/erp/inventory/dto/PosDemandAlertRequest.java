package com.erp.inventory.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

public record PosDemandAlertRequest(
        @NotNull(message = "Product ID is required")
        UUID productId,

        @NotNull(message = "Missing quantity is required")
        @Positive(message = "Missing quantity must be positive")
        Integer missingQty,

        @NotNull(message = "Location ID is required")
        UUID locationId
) {
}
