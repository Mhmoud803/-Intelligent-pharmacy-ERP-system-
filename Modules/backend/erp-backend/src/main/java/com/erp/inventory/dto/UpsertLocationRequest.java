package com.erp.inventory.dto;

import com.erp.shared.enums.LocationStatus;
import com.erp.shared.enums.LocationType;

public record UpsertLocationRequest(
        String locationName,
        LocationType locationType,
        Integer parentLocationId,
        Boolean isDirectToMain,
        String address,
        LocationStatus status
) {
}
