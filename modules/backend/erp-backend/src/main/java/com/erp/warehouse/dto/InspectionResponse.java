package com.erp.warehouse.dto;

import java.time.LocalDateTime;

public record InspectionResponse(
        Long id,
        Long receiptId,
        String status,
        Long inspectedById,
        LocalDateTime inspectedAt,
        String notes
) {}
