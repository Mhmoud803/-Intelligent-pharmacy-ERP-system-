package com.erp.inventory.dto;

import java.time.Instant;

public record InventoryAlertDto(
        Long id,
        String alertType,
        Integer productId,
        Integer batchId,
        String message,
        Boolean readFlag,
        Instant createdAt
) {}
