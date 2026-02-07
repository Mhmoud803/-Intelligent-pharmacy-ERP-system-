package com.erp.inventory.dto;

import java.time.LocalDate;

/**
 * DTO for replenishment request response
 */
public record ReplenishmentRequestDto(
    Long id,
    Integer productId,
    String productName,
    Integer locationId,
    String locationName,
    Integer supplierId,
    String supplierName,
    Integer requestedQty,
    String status,
    LocalDate requestedDate
) {}

