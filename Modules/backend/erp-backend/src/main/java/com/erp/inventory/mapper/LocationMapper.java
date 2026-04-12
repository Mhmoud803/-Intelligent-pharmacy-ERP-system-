package com.erp.inventory.mapper;

import com.erp.inventory.dto.LocationDto;
import com.erp.inventory.entity.Location;
import org.springframework.stereotype.Component;

@Component
public class LocationMapper {

    public LocationDto toDto(Location entity) {
        if (entity == null) return null;
        Integer parentId = entity.getParentLocation() != null ? entity.getParentLocation().getId() : null;
        String parentName = entity.getParentLocation() != null ? entity.getParentLocation().getLocationName() : null;
        return new LocationDto(
                entity.getId(),
                entity.getLocationName(),
                entity.getLocationType(),
                parentId,
                parentName,
                entity.getIsDirectToMain(),
                entity.getAddress(),
                entity.getStatus()
        );
    }
}
