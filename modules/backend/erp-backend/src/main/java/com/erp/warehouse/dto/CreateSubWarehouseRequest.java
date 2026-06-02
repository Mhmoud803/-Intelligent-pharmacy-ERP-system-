package com.erp.warehouse.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request DTO for creating a new sub-warehouse (strictly WAREHOUSE type, not BRANCH).
 * UUID generation is handled automatically by the backend; do NOT pass a locationId.
 */
public record CreateSubWarehouseRequest(

        @NotBlank(message = "Warehouse name is required")
        @Size(max = 100, message = "Warehouse name must not exceed 100 characters")
        String name,

        @Size(max = 255, message = "Address must not exceed 255 characters")
        String address,

        Integer capacity
) {}
