package com.erp.common.service;

import java.util.Optional;
import java.util.UUID;

public interface WarehouseLocationResolver {
    /**
     * Resolves the Inventory location ID associated with a given Warehouse ID.
     * @param warehouseId the ID of the warehouse
     * @return the associated location UUID, or empty if not found/no location set
     */
    Optional<UUID> resolveLocationId(Long warehouseId);
}
