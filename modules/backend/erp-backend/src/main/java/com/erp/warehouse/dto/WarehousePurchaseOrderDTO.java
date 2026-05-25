package com.erp.warehouse.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record WarehousePurchaseOrderDTO(
    Long id,
    Long warehouseId,
    Integer productId,
    String productName,
    Integer supplierId,
    Integer requestedQty,
    String status,
    LocalDate requestedDate,
    LocalDateTime createdAt,
    String rejectionReason,
    LocalDateTime receivedDate
) {
}
