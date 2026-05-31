package com.erp.inventory.dto;

import java.util.List;

import java.util.UUID;

public record ProductDto(
        UUID id,
        String name,
        String barcode,
        String sku,
        String scientificName,
        String description,
        Integer cost,
        Integer sellingPrice,
        Boolean isDrug,
        Boolean controlledSubstance,
        Integer measurementUnitId,
        String measurementUnitName,
        Integer safetyStockMin,
        Integer reorderQuantity,
        Integer preferredSupplierId,
        String preferredSupplierName,
        AtcCodeDto atcCode,
        List<CategorySummaryDto> categories,
        List<ProductIngredientDto> ingredients,
        String primaryCategory,
        String manufacturer
) {
}


