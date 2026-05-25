package com.erp.inventory.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record MissingProductRequestDto(
        @NotBlank(message = "Requested name is required")
        String requestedName,

        @Positive(message = "Requested quantity must be positive")
        Integer requestedQty
) {
}
