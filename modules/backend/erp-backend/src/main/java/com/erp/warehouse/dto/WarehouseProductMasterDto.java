package com.erp.warehouse.dto;

import java.util.UUID;

public record WarehouseProductMasterDto(
        UUID id,
        String name,
        String sku,
        String barcode,
        Integer cost,
        Integer sellingPrice,
        String primaryCategory,
        long activeBatchesCount
) {}
