package com.erp.inventory.dto;

import com.erp.shared.enums.LocationStatus;
import com.erp.shared.enums.LocationType;

import java.util.UUID;

public record UpsertLocationRequest(
        String locationName,
        LocationType locationType,
        UUID parentLocationId,
        Boolean isDirectToMain,
        String address,
        LocationStatus status
) {
}
