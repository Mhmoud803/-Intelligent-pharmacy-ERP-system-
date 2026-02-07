package com.erp.inventory.dto;

/**
 * DTO for products with low stock levels
 */
public record LowStockProductDto(
    Integer productId,
    String productName,
    String sku,
    Integer categoryId,
    String categoryName,
    Integer locationId,
    String locationName,
    Integer currentStock,
    Integer threshold,
    Integer suggestedReorderQty,
    Integer supplierId,
    String supplierName,
    boolean hasOpenRequest
) {}

