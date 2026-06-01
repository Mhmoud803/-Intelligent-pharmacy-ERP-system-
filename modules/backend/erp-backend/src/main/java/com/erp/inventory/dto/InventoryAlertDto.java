package com.erp.inventory.dto;

import java.time.Instant;

import java.util.UUID;

public record InventoryAlertDto(
        UUID id,
        String alertType,
        UUID productId,
        UUID batchId,
        String message,
        Boolean readFlag,
        Instant createdAt
) {}
