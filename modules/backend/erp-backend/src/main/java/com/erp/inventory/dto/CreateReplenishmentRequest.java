package com.erp.inventory.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * DTO for creating a replenishment request from low stock alerts
 */
public record CreateReplenishmentRequest(
    @NotNull(message = "Product ID is required")
    UUID productId,

    @NotNull(message = "Requested quantity is required")
    @Min(value = 1, message = "Requested quantity must be greater than 0")
    Integer requestedQty,

    UUID locationId,
    
    UUID targetLocationId,
    
    String notes
) {}

