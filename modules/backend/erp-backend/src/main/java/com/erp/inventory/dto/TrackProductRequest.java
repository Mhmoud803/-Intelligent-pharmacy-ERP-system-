package com.erp.inventory.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.UUID;

@Data
public class TrackProductRequest {

    @NotNull(message = "Product ID cannot be null")
    private UUID productId;

    @NotNull(message = "Location ID cannot be null")
    private UUID locationId;

    @NotNull(message = "Min Stock Level cannot be null")
    @Min(value = 0, message = "Min Stock Level must be 0 or greater")
    private Integer minStockLevel;
}
