package com.erp.warehouse.dto;

import java.time.LocalDateTime;

public record NodeResponse(
        Long id,
        String name,
        Long warehouseId,
        String warehouseName,
        String location,
        Boolean active,
        LocalDateTime createdAt
) {}
