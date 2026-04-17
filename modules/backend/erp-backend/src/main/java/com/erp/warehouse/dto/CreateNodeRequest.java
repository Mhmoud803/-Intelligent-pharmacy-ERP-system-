package com.erp.warehouse.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateNodeRequest(
        @NotBlank(message = "Node name is required")
        String name,

        @NotNull(message = "Warehouse ID is required")
        @Positive(message = "Warehouse ID must be positive")
        Long warehouseId,

        String location
) {}
