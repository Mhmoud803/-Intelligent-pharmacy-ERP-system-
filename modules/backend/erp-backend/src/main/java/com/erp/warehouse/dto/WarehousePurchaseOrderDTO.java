package com.erp.warehouse.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import java.util.UUID;

public record WarehousePurchaseOrderDTO(
    Long id,
    Long warehouseId,
    UUID productId,
    String productName,
    Integer requestedQty,
    String status,
    LocalDate requestedDate,
    LocalDateTime createdAt,
    String rejectionReason,
    LocalDateTime receivedDate
) {
}
