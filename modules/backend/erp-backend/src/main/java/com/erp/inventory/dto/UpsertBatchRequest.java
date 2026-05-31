package com.erp.inventory.dto;

import com.erp.inventory.enums.StockType;

import java.time.LocalDate;

import java.util.UUID;

public record UpsertBatchRequest(
        UUID productId,
        
        String batchNumber, // Optional
        
        Integer cost,
        Integer supplierId,
        LocalDate manufacturingDate,
        LocalDate expiryDate,
        LocalDate receivingDate,
        LocalDate alertDate,
        LocalDate clearanceDate,
        UUID parentBatchId
) {
}
