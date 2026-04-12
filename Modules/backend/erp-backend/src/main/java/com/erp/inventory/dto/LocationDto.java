package com.erp.inventory.dto;

import com.erp.shared.enums.LocationStatus;
import com.erp.shared.enums.LocationType;

public record LocationDto(
        Integer id,
        String locationName,
        LocationType locationType,
        Integer parentLocationId,
        String parentLocationName,
        Boolean isDirectToMain,
        String address,
        LocationStatus status
) {
}
