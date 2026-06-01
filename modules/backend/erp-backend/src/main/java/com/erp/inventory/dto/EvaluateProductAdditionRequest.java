package com.erp.inventory.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record EvaluateProductAdditionRequest(
        @NotNull Long requestId,
        @Valid @NotNull CreateProductRequest product
) {}
