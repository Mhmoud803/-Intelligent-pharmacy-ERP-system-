package com.erp.warehouse.dto;

public record NodeStockResponse(
        Long id,
        Integer productId,
        String productName,
        Integer availableQuantity,
        Integer reorderThreshold,
        String stockStatus
) {}
