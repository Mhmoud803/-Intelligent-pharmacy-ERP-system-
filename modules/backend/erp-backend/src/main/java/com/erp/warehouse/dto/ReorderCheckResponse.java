package com.erp.warehouse.dto;

import java.util.UUID;

public record ReorderCheckResponse(
        UUID productId,
        Long warehouseId,
        boolean needsReorder,
        int currentThreshold
) {}
