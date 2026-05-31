package com.erp.inventory.dto;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record UpsertStockLevelRequest(
        @NotNull UUID productId,
        @NotNull UUID locationId,
        String stockType,
        @NotNull Integer onHandQuantity,
        String dispatchMethod
) {
}
