package com.erp.inventory.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateProductRequest(
        @NotBlank @Size(max = 40) String name,
        @Size(max = 130) String barcode,
        @Size(max = 64) String sku,
        @Size(max = 40) String scientificName,
        String description,
        @Min(0) Integer cost,
        @Min(0) Integer sellingPrice,
        Boolean isDrug,
        Boolean controlledSubstance,
        Integer measurementUnitId,
        @Min(0) Integer safetyStockMin,
        @Min(0) Integer reorderQuantity,
        Integer preferredSupplierId,
        Integer atcId,
        Integer primaryCategoryId,
        String manufacturer
) {
}


