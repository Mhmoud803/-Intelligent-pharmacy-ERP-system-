package com.erp.inventory.mapper;

import com.erp.inventory.dto.MeasurementUnitDto;
import com.erp.inventory.entity.MeasurementUnit;
import org.springframework.stereotype.Component;

@Component
public class MeasurementUnitMapper {

    public MeasurementUnitDto toDto(MeasurementUnit entity) {
        if (entity == null) return null;
        return new MeasurementUnitDto(
                entity.getId(),
                entity.getName(),
                entity.getBaseUnit(),
                entity.getConversionFactor(),
                entity.getDescription(),
                entity.getSymbol()
        );
    }
}
