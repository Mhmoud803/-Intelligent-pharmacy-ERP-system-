package com.erp.warehouse.dto;

import java.util.UUID;

public record TransferItemResponse(
        Long id,
        UUID productId,
        String productName,
        String batchNumber,
        Integer quantity
) {}
