package com.erp.pos.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CartItemDTO(
        @NotNull Integer productId,
        @NotNull @Min(1) Integer quantity
) {
}
