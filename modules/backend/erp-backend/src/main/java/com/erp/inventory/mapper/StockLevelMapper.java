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
        
        int currentQty = totalValidQuantity != null ? totalValidQuantity : (entity.getOnHandQuantity() != null ? entity.getOnHandQuantity() : 0);
        int minStock = entity.getMinStockLevel() != null ? entity.getMinStockLevel() : 0;
        
        String status = "normal";
        if (currentQty == 0 || currentQty < minStock) {
            status = "critical";
        } else if (currentQty <= minStock * 1.5) {
            status = "low";
        }
        
        return new StockLevelDto(
                entity.getId(),
                entity.getProduct().getId(),
                entity.getProduct().getName(),
                entity.getLocation().getId(),
                entity.getLocation().getLocationName(),
                entity.getStockType(),
                entity.getOnHandQuantity(),
                totalValidQuantity,
                entity.getDispatchMethod(),
                entity.getMinStockLevel(),
                status
        );
    }
}
