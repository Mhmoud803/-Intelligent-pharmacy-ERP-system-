package com.erp.warehouse.dto;

public record WarehouseResponse(
        Long id,
        String name,
        String location,
        Integer capacity,
        Integer locationId
) {}
