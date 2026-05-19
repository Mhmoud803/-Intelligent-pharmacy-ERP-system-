package com.erp.inventory.repository;

/**
 * Spring Data projection for native POS product search queries.
 */
public interface PosProductStockProjection {

    Integer getProductId();

    String getName();

    String getBarcode();

    Integer getSellingPrice();

    Integer getAvailableStock();
}
