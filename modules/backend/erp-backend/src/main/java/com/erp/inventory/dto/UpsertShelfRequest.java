package com.erp.inventory.dto;

public record UpsertShelfRequest(
        Integer locationId,  // Optional: locationId comes from URL path in create endpoint
        Integer onHandQty,
        String dispatchMethod
) {
}
