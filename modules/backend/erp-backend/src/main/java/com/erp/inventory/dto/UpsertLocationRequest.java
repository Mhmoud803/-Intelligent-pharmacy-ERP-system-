package com.erp.inventory.dto;

import com.erp.shared.enums.LocationStatus;
import com.erp.shared.enums.LocationType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UpsertLocationRequest(
        @NotBlank String locationName,
        @NotNull LocationType locationType,
        Integer parentLocationId,
        Boolean isDirectToMain,
        String address,
        LocationStatus status
) {
}
