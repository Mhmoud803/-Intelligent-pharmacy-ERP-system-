package com.erp.warehouse.dto;

import java.time.LocalDate;
import java.util.UUID;

public record WarehouseBatchDto(
        UUID id,
        UUID productId,
        String productName,
        String batchNumber,
        Integer quantity,
        LocalDate expiryDate
) {}
