package com.erp.inventory.repository;

record PosProductStockRow(
        Integer productId,
        String name,
        String barcode,
        Integer sellingPrice,
        Integer availableStock
) implements PosProductStockProjection {

    @Override
    public Integer getProductId() {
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
