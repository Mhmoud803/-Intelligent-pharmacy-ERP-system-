package com.erp.warehouse.dto;

import java.time.LocalDateTime;

import java.util.UUID;

public record StockRequestResponse(
        Long id,
        Long nodeId,
        String nodeName,
        UUID productId,
        String productName,
        Integer requestedQuantity,
        String status,
        String sourceDescription,
        LocalDateTime createdAt,
        LocalDateTime resolvedAt
) {}
