package com.erp.warehouse.dto;

import java.util.UUID;

public record WarehouseResponse(
        Long id,
        String name,
        String location,
        Integer capacity,
        UUID locationId,
        Boolean isMainWarehouse
) {}
