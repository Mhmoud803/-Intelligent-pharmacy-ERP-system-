package com.erp.inventory.dto;

import java.time.LocalDate;

public record NearExpiryBatchDto(
        Integer batchId,
        Integer productId,
        String productName,
        String batchNumber,
        LocalDate expiryDate,
        Integer quantity
) {}
