package com.erp.inventory.repository;

import java.util.UUID;

record PosProductStockRow(
        UUID productId,
        String name,
        String barcode,
        Integer sellingPrice,
        Integer availableStock
) implements PosProductStockProjection {

    @Override
    public UUID getProductId() {
        return productId;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public String getBarcode() {
        return barcode;
    }

    @Override
    public Integer getSellingPrice() {
        return sellingPrice;
    }

    @Override
    public Integer getAvailableStock() {
        return availableStock;
    }
}
