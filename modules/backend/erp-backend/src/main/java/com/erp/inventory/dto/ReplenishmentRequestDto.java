package com.erp.inventory.dto;

import java.time.LocalDate;
import java.util.UUID;

/**
 * DTO for replenishment request response
 */
public record ReplenishmentRequestDto(
    Long id,
    UUID productId,
    String productName,
    UUID locationId,
    String locationName,
    Integer supplierId,
    String supplierName,
    Integer requestedQty,
    String status,
    LocalDate requestedDate,
    UUID targetLocationId
) {}

