package com.erp.inventory.repository;

import java.util.UUID;

/**
 * Spring Data projection for native POS product search queries.
 */
public interface PosProductStockProjection {

    UUID getProductId();

    String getName();

    String getBarcode();

    Integer getSellingPrice();

    Integer getAvailableStock();
}
