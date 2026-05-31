package com.erp.warehouse.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateWarehouseRequest(

        @NotBlank(message = "Warehouse name is required")
        @Size(max = 100, message = "Warehouse name must not exceed 100 characters")
        String name,

        @Size(max = 255, message = "Location must not exceed 255 characters")
        String location,

        @Positive(message = "Capacity must be positive")
        Integer capacity,

        UUID locationId
) {}
