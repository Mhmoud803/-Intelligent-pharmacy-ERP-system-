package com.erp.inventory.repository;

import java.util.UUID;

/**
 * Native SQL fragments for POS product search (PostgreSQL).
 */
final class PosProductSql {

    private PosProductSql() {
    }

    static String getAvailableStockSql(UUID locationId) {
        String base = """
            (
                SELECT COALESCE(SUM(sl.on_hand_quantity), 0)
                FROM stock_level sl
                WHERE sl.product_id = p.product_id
                  AND LOWER(sl.stock_type) IN ('available', 'sellable')
            """;
        if (locationId != null) {
            base += "      AND sl.location_id = CAST(:locationId AS UUID)\n";
        }
        return base + ")\n";
    }

    static String getInStockWhere(UUID locationId) {
        return getAvailableStockSql(locationId) + " > 0";
    }

    static String getPosProductSelect(UUID locationId) {
        return """
            SELECT p.product_id    AS productId,
                   p.name          AS name,
                   p.barcode       AS barcode,
                   p.selling_price AS sellingPrice,
                   CAST(%s AS INTEGER) AS availableStock
            FROM products p
            WHERE %s
            """.formatted(getAvailableStockSql(locationId), getInStockWhere(locationId));
    }

    static String getCountInStock(UUID locationId) {
        return """
            SELECT COUNT(*)
            FROM products p
            WHERE %s
            """.formatted(getInStockWhere(locationId));
    }

    static String countWhere(String whereClause) {
        return """
                SELECT COUNT(*)
                FROM products p
                WHERE %s
                """.formatted(whereClause);
    }
}
