package com.erp.warehouse.dto;

import java.util.UUID;

/**
 * Response DTO for a newly created sub-warehouse.
 * Contains both the Warehouse operational ID (Long) and the auto-generated Location UUID.
 */
public record SubWarehouseResponse(
        Long warehouseId,
        UUID locationId,
        String name,
        String address,
        Integer capacity,
        Boolean isMainWarehouse,
        int stockLevelsSeedCount
) {}
