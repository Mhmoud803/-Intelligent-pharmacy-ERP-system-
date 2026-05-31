package com.erp.inventory.repository;

/**
 * Native SQL fragments for POS product search (PostgreSQL).
 */
final class PosProductSql {

    private PosProductSql() {
    }

    static final String AVAILABLE_STOCK = """
            (
                SELECT COALESCE(SUM(sl.on_hand_quantity), 0)
                FROM stock_level sl
                WHERE sl.product_id = p.product_id
                  AND LOWER(sl.stock_type) IN ('available', 'sellable')
            )
            """;

    static final String IN_STOCK_WHERE = AVAILABLE_STOCK + " > 0";

    static final String POS_PRODUCT_SELECT = """
            SELECT p.product_id    AS productId,
                   p.name          AS name,
                   p.barcode       AS barcode,
                   p.selling_price AS sellingPrice,
                   CAST(%s AS INTEGER) AS availableStock
            FROM products p
            WHERE %s
            """.formatted(AVAILABLE_STOCK, IN_STOCK_WHERE);

    static final String COUNT_IN_STOCK = """
            SELECT COUNT(*)
            FROM products p
            WHERE %s
            """.formatted(IN_STOCK_WHERE);

    static String countWhere(String whereClause) {
        return """
                SELECT COUNT(*)
                FROM products p
                WHERE %s
                """.formatted(whereClause);
    }
}
