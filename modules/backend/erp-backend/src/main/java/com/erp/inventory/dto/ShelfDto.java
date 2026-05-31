package com.erp.inventory.dto;

import java.util.UUID;

public record ShelfDto(
                Integer id,
                UUID locationId,
                String locationName,
                Integer onHandQty,
                String dispatchMethod) {
}
