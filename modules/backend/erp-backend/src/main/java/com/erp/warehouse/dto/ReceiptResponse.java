package com.erp.warehouse.dto;

import java.time.LocalDateTime;
import java.util.List;

public record ReceiptResponse(
        Long id,
        Long poId,
        Long warehouseId,
        String warehouseName,
        Long supplierId,
        String supplierName,
        String status,
        LocalDateTime receivedAt,
        LocalDateTime createdAt,
        Long createdById,
        List<ReceiptLineResponse> lines,
        List<InspectionResponse> inspections
) {}
