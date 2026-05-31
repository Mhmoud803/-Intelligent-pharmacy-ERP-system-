package com.erp.inventory.dto;

import java.util.UUID;

public record UpsertShelfRequest(
        UUID locationId,  // Optional: locationId comes from URL path in create endpoint
        Integer onHandQty,
        String dispatchMethod
) {
}
