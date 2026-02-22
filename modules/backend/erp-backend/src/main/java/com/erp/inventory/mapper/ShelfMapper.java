package com.erp.inventory.mapper;

import com.erp.inventory.dto.ShelfDto;
import com.erp.inventory.entity.Shelf;
import org.springframework.stereotype.Component;

@Component
public class ShelfMapper {

    public ShelfDto toDto(Shelf entity) {
        if (entity == null) return null;
        return new ShelfDto(
                entity.getId(),
                entity.getLocation().getId(),
                entity.getLocation().getLocationName(),
                entity.getOnHandQty(),
                entity.getDispatchMethod()
        );
    }
}
