package com.erp.inventory.mapper;

import com.erp.inventory.dto.StockLevelDto;
import com.erp.inventory.entity.StockLevel;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class StockLevelMapper {

    public StockLevelDto toDto(StockLevel entity) {
        return toDto(entity, null);
    }

    public StockLevelDto toDto(StockLevel entity, Integer totalValidQuantity) {
        if (entity == null) return null;
        return new StockLevelDto(
                entity.getId(),
                entity.getProduct().getId(),
                entity.getProduct().getName(),
                entity.getLocation().getId(),
                entity.getLocation().getLocationName(),
                entity.getStockType(),
                entity.getOnHandQuantity(),
                totalValidQuantity,
                entity.getDispatchMethod()
        );
    }
}
