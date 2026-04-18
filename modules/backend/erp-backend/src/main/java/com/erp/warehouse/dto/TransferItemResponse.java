package com.erp.warehouse.dto;

public record TransferItemResponse(
        Long id,
        Integer productId,
        String productName,
        String batchNumber,
        Integer quantity
) {}
