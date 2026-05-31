package com.erp.inventory.dto;

import java.util.UUID;

public record BatchShelfAllocationDto(
        Integer id,
        UUID batchId,
        String batchNumber,
        Integer shelfId,
        UUID locationId,
        String locationName,
        Integer quantity,
        Integer threshold
) {
}
