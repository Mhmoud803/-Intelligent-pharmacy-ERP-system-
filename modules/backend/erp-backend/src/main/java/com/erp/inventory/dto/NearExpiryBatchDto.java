package com.erp.inventory.dto;

import java.time.LocalDate;

import java.util.UUID;

public record NearExpiryBatchDto(
        UUID batchId,
        UUID productId,
        String productName,
        String batchNumber,
        LocalDate expiryDate
) {}
