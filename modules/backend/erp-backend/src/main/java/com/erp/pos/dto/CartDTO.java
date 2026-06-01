package com.erp.pos.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;

import java.util.List;

public record CartDTO(
        @NotEmpty List<@Valid CartItemDTO> items,
        @NotBlank
        @Pattern(regexp = "CASH|CARD", message = "paymentMethod must be CASH or CARD")
        String paymentMethod,
        java.util.UUID locationId
) {
}
