package com.erp.inventory.dto;

import com.erp.inventory.enums.StockType;

import java.time.LocalDate;

public record UpsertBatchRequest(
        Integer productId,
        
        Integer locationId,
        
        StockType stockType,
        
        Integer quantity,
        
        String batchNumber, // Optional
        
        Integer cost,
        Integer supplierId,
        LocalDate manufacturingDate,
        LocalDate expiryDate,
        LocalDate receivingDate,
        LocalDate alertDate,
        LocalDate clearanceDate,
        Integer parentBatchId
) {
}
