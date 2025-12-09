package com.erp.inventory.dto;

public record MeasurementUnitDto(
        Integer id,
        String name,
        Boolean isBaseUnit,
        Integer conversionFactor,
        String description,
        String code
) {
}


