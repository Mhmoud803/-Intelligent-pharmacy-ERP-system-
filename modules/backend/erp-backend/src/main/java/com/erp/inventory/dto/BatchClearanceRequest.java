package com.erp.inventory.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BatchClearanceRequest(
        @NotBlank @Size(max = 500) String reason,
        @NotNull @Min(0) Integer quantityToDeduct
) {
}
