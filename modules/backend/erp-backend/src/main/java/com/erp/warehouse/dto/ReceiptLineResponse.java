package com.erp.warehouse.dto;

import java.time.LocalDate;

public record ReceiptLineResponse(
        Long id,
        Integer productId,
        String productName,
        Integer orderedQuantity,
        Integer qtyReceived,
        String batchNumber,
        LocalDate expiryDate
) {}
