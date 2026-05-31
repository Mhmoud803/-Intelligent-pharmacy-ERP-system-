package com.erp.warehouse.dto;

import java.util.UUID;

public record NodeStockResponse(
        Long id,
        UUID productId,
        String productName,
        Integer availableQuantity,
        Integer reorderThreshold,
        String stockStatus
) {}
