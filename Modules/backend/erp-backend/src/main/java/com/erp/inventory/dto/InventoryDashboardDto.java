package com.erp.inventory.dto;

public record InventoryDashboardDto(
        long totalProducts,
        int lowStockCount,
        long nearExpiryCount,
        long totalInventoryValue
) {
}
