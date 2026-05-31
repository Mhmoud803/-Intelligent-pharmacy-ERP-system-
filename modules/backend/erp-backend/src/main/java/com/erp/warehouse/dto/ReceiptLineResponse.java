package com.erp.warehouse.dto;

import java.time.LocalDate;

import java.util.UUID;

public record ReceiptLineResponse(
        Long id,
        UUID productId,
        String productName,
        Integer orderedQuantity,
        Integer qtyReceived,
        String batchNumber,
        LocalDate expiryDate
) {}
