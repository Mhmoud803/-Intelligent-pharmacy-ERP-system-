package com.erp.inventory.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

@Repository
public class PosProductRepositoryImpl implements PosProductRepositoryCustom {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Optional<PosProductStockProjection> findInStockByBarcode(String barcode, java.util.UUID locationId) {
        Query query = entityManager.createNativeQuery(
                PosProductSql.getPosProductSelect(locationId) + " AND p.barcode = :barcode LIMIT 1");
        query.setParameter("barcode", barcode);
        if (locationId != null) query.setParameter("locationId", locationId);
        return mapRows(query).stream().findFirst();
    }

    @Override
    public Page<PosProductStockProjection> searchInStockByName(String namePattern, java.util.UUID locationId, Pageable pageable) {
        String where = PosProductSql.getInStockWhere(locationId) + " AND LOWER(p.name) LIKE LOWER(:namePattern)";
        return queryPage(
                PosProductSql.getPosProductSelect(locationId) + " AND LOWER(p.name) LIKE LOWER(:namePattern) ORDER BY p.name ASC",
                PosProductSql.countWhere(where),
                pageable,
                q -> {
                    q.setParameter("namePattern", namePattern);
                    if (locationId != null) q.setParameter("locationId", locationId);
                });
    }

    @Override
    public Page<PosProductStockProjection> findRecentlySoldInStock(java.util.UUID locationId, Pageable pageable) {
        String sql = """
                SELECT p.product_id    AS productId,
                       p.name          AS name,
                       p.barcode       AS barcode,
                       p.selling_price AS sellingPrice,
                       CAST(%s AS INTEGER) AS availableStock
                FROM products p
                INNER JOIN (
                    SELECT sti.product_id,
                           MAX(st.transaction_timestamp) AS last_sold_at
                    FROM sale_transaction_item sti
                    INNER JOIN sale_transaction st ON st.sale_id = sti.sale_id
                    WHERE st.status = 'COMPLETED'
                    GROUP BY sti.product_id
                ) recent ON recent.product_id = p.product_id
                WHERE %s
                ORDER BY recent.last_sold_at DESC
                """.formatted(PosProductSql.getAvailableStockSql(locationId), PosProductSql.getInStockWhere(locationId));

        String countSql = """
                SELECT COUNT(*)
                FROM products p
                INNER JOIN (
                    SELECT sti.product_id
                    FROM sale_transaction_item sti
                    INNER JOIN sale_transaction st ON st.sale_id = sti.sale_id
                    WHERE st.status = 'COMPLETED'
                    GROUP BY sti.product_id
                ) recent ON recent.product_id = p.product_id
                WHERE %s
                """.formatted(PosProductSql.getInStockWhere(locationId));

        return queryPage(sql, countSql, pageable, q -> {
            if (locationId != null) q.setParameter("locationId", locationId);
        });
    }

    @Override
    public Page<PosProductStockProjection> findAllInStock(java.util.UUID locationId, Pageable pageable) {
        return queryPage(
                PosProductSql.getPosProductSelect(locationId) + " ORDER BY p.name ASC",
                PosProductSql.getCountInStock(locationId),
                pageable,
                q -> {
                    if (locationId != null) q.setParameter("locationId", locationId);
                });
    }

    private Page<PosProductStockProjection> queryPage(
            String sql,
            String countSql,
            Pageable pageable,
            Consumer<Query> parameterBinder) {

        Query dataQuery = entityManager.createNativeQuery(sql);
        parameterBinder.accept(dataQuery);
        dataQuery.setFirstResult((int) pageable.getOffset());
        dataQuery.setMaxResults(pageable.getPageSize());
        List<PosProductStockProjection> content = mapRows(dataQuery);

        Query countQuery = entityManager.createNativeQuery(countSql);
        parameterBinder.accept(countQuery);
        long total = ((Number) countQuery.getSingleResult()).longValue();

        return new PageImpl<>(content, pageable, total);
    }

    @SuppressWarnings("unchecked")
    private List<PosProductStockProjection> mapRows(Query query) {
        List<Object[]> rows = query.getResultList();
        return rows.stream().map(this::mapRow).toList();
    }

    private java.util.UUID convertToUuid(Object obj) {
        if (obj == null) {
            return null;
        }
        if (obj instanceof java.util.UUID) {
            return (java.util.UUID) obj;
        }
        if (obj instanceof byte[] bytes) {
            if (bytes.length == 16) {
                java.nio.ByteBuffer byteBuffer = java.nio.ByteBuffer.wrap(bytes);
                long high = byteBuffer.getLong();
                long low = byteBuffer.getLong();
                return new java.util.UUID(high, low);
            }
        }
        if (obj instanceof String str) {
            return java.util.UUID.fromString(str);
        }
        throw new IllegalArgumentException("Cannot convert object to UUID: " + obj.getClass().getName());
    }

    private PosProductStockProjection mapRow(Object[] row) {
        return new PosProductStockRow(
                convertToUuid(row[0]),
                (String) row[1],
                (String) row[2],
                row[3] != null ? ((Number) row[3]).intValue() : null,
                row[4] != null ? ((Number) row[4]).intValue() : 0
        );
    }
}
