package com.erp.warehouse.dto;

import java.util.UUID;

public record WarehouseProductSumDto(
        UUID productId,
        String productName,
        String sku,
        Integer totalValidQuantity
) {}
