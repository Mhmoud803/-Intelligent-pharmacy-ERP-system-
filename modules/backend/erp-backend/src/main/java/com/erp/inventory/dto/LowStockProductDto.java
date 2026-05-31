package com.erp.inventory.dto;

/**
 * DTO for products with low stock levels
 */
import java.util.UUID;

public record LowStockProductDto(
    UUID productId,
    String productName,
    String sku,
    Integer categoryId,
    String categoryName,
    UUID locationId,
    String locationName,
    Integer currentStock,
    Integer threshold,
    Integer suggestedReorderQty,
    Integer supplierId,
    String supplierName,
    boolean hasOpenRequest
) {}

