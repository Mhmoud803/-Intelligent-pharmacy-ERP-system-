package com.erp.inventory.dto;

import java.util.List;

/**
 * Full product details including stock per location and batch summary (POV-INV-003).
 */
public record ProductDetailDto(
        ProductDto product,
        Integer primarySupplierId,
        List<StockLevelDto> stockPerLocation,
        List<BatchDto> batchSummary
) {}
