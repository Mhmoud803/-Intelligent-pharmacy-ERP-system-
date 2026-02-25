package com.erp.warehouse.dto;

import java.time.LocalDateTime;

public record StockRequestResponse(
        Long id,
        Long nodeId,
        String nodeName,
        Integer productId,
        String productName,
        Integer requestedQuantity,
        String status,
        String sourceDescription,
        LocalDateTime createdAt,
        LocalDateTime resolvedAt
) {}
