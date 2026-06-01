package com.erp.inventory.dto;

import java.util.UUID;

public record StockLevelDto(
        UUID id,
        UUID productId,
        String productName,
        UUID locationId,
        String locationName,
        String stockType,
        Integer onHandQuantity,
        Integer totalValidQuantity,
        String dispatchMethod,
        Integer reorderQty,
        String status
) {
}
