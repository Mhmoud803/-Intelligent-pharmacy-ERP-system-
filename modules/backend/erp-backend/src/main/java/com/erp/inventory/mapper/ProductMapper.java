package com.erp.inventory.mapper;

import com.erp.inventory.dto.AtcCodeDto;
import com.erp.inventory.dto.CategorySummaryDto;
import com.erp.inventory.dto.ProductDto;
import com.erp.inventory.dto.ProductIngredientDto;
import com.erp.inventory.entity.Product;
import com.erp.inventory.entity.ProductIngredient;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ProductMapper {

    public ProductDto toDto(Product entity) {
        if (entity == null) return null;
        List<CategorySummaryDto> categories = entity.getCategories().stream()
                .map(c -> new CategorySummaryDto(c.getId(), c.getName()))
                .toList();
        List<ProductIngredientDto> ingredients = entity.getIngredients().stream()
                .map(this::toIngredientDto)
                .toList();
        Integer muId = entity.getMeasurementUnit() != null ? entity.getMeasurementUnit().getId() : null;
        String muName = entity.getMeasurementUnit() != null ? entity.getMeasurementUnit().getName() : null;
        AtcCodeDto atcCodeDto = entity.getAtcCode() != null ? 
                new AtcCodeDto(entity.getAtcCode().getId(), entity.getAtcCode().getCode(), entity.getAtcCode().getName(), entity.getAtcCode().getDescription()) 
                : null;
        String primaryCategory = entity.getPrimaryCategory() != null ? entity.getPrimaryCategory().getName() : null;
        return new ProductDto(
                entity.getId(),
                entity.getName(),
                entity.getBarcode(),
                entity.getSku(),
                entity.getScientificName(),
                entity.getDescription(),
                entity.getCost(),
                entity.getSellingPrice(),
                entity.getIsDrug(),
                entity.getControlledSubstance(),
                muId,
                muName,
                entity.getSafetyStockMin(),
                entity.getReorderQuantity(),
                entity.getPreferredSupplierId(),
                null, // preferredSupplierName: resolve via supplier service if needed
                atcCodeDto,
                categories,
                ingredients,
                primaryCategory,
                entity.getManufacturer()
        );
    }

    public ProductIngredientDto toIngredientDto(ProductIngredient pi) {
        if (pi == null || pi.getIngredient() == null) return null;
        return new ProductIngredientDto(
                pi.getIngredient().getId(),
                pi.getIngredient().getName(),
                pi.getAmount()
        );
    }
}
