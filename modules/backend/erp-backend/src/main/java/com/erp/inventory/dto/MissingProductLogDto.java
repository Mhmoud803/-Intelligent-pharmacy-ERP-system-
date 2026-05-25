package com.erp.inventory.dto;

import java.time.LocalDateTime;

public record MissingProductLogDto(
        Integer id,
        String requestedName,
        Integer requestedQty,
        String status,
        LocalDateTime createdAt
) {
}
