package com.erp.inventory.dto;

import com.erp.shared.enums.LocationStatus;
import com.erp.shared.enums.LocationType;

import java.util.UUID;

public record LocationDto(
        UUID id,
        String locationName,
        LocationType locationType,
        UUID parentLocationId,
        String parentLocationName,
        Boolean isDirectToMain,
        String address,
        LocationStatus status
) {
}
