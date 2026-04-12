package com.erp.inventory.dto;

import jakarta.validation.constraints.NotNull;

public record AttachCategoryRequest(
        @NotNull Integer categoryId
) {
}


