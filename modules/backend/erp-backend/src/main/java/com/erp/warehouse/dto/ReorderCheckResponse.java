package com.erp.warehouse.dto;

public record ReorderCheckResponse(
        Integer productId,
        Long warehouseId,
        boolean needsReorder,
        int currentThreshold
) {}
