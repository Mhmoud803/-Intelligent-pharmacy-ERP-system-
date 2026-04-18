package com.erp.warehouse.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateReceiptRequest(

        @NotNull(message = "Purchase order ID is required")
        @Positive(message = "Purchase order ID must be positive")
        Long poId,

        @NotNull(message = "Warehouse ID is required")
        @Positive(message = "Warehouse ID must be positive")
        Long warehouseId,

        Long createdBy
) {}
