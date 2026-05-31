package com.erp.inventory.dto;

import com.erp.inventory.enums.StockType;

import java.time.LocalDate;

import java.util.UUID;

public record BatchDto(
        UUID id,
        UUID productId,
        String productName,
        String batchNumber,
        Integer cost,
        Integer supplierId,
        LocalDate manufacturingDate,
        LocalDate expiryDate,
        LocalDate receivingDate,
        LocalDate alertDate,
        LocalDate clearanceDate,
        String clearanceReason,
        UUID parentBatchId
) {
}
