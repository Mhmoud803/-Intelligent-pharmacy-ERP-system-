package com.erp.inventory.service;

import com.erp.inventory.dto.CreateReplenishmentRequest;
import com.erp.inventory.dto.LowStockProductDto;
import com.erp.inventory.dto.ReplenishmentRequestDto;
import com.erp.inventory.exception.NotFoundException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class LowStockService {

    private final JdbcTemplate jdbcTemplate;

    public LowStockService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Get all products with stock below their threshold.
     * Uses safety_stock_min from Products table if available, otherwise defaults to 10.
     * Stock is calculated from location_stock_level table.
     */
    @Transactional(readOnly = true)
    public List<LowStockProductDto> getLowStockProducts(String search, Integer categoryId, Integer locationId) {
        StringBuilder sql = new StringBuilder();
        // NOTE: Use safety_stock_min from lowercase products table (where JPA inserts data)
        // Fall back to uppercase "Products" table for legacy data, then default to 10
        sql.append("""
            SELECT 
                p.product_id,
                p.name AS product_name,
                COALESCE(p.sku, p.barcode) AS sku,
                c.cat_id AS category_id,
                c.name AS category_name,
                sl.location_id,
                l.location_name,
                COALESCE(sl.on_hand_quantity, 0) AS current_stock,
                COALESCE(
                    p.safety_stock_min,
                    (SELECT safety_stock_min FROM "Products" WHERE product_id = p.product_id),
                    10
                ) AS threshold,
                COALESCE(
                    p.reorder_quantity,
                    (SELECT reorder_quantity FROM "Products" WHERE product_id = p.product_id),
                    GREATEST(
                        COALESCE(p.safety_stock_min, 10) - COALESCE(sl.on_hand_quantity, 0),
                        10
                    )
                ) AS suggested_reorder_qty,
                sp.supplier_id,
                s.supplier_name,
                CASE 
                    WHEN EXISTS (
                        SELECT 1 FROM replenishment_request rr 
                        WHERE rr.product_id = p.product_id 
                        AND (sl.location_id IS NULL OR rr.req_loc_id = sl.location_id)
                        AND CAST(rr.status AS text) IN ('OPEN', 'DRAFT')
                    ) THEN true 
                    ELSE false 
                END AS has_open_request
            FROM products p
            LEFT JOIN location_stock_level sl ON p.product_id = sl.product_id
            LEFT JOIN location l ON sl.location_id = l.location_id
            LEFT JOIN product_category pc ON p.product_id = pc.product_id
            LEFT JOIN categories c ON pc.category_id = c.cat_id
            LEFT JOIN "Supplier_Product" sp ON p.product_id = sp.product_id
            LEFT JOIN "Supplier" s ON sp.supplier_id = s.supplier_id
            WHERE COALESCE(sl.on_hand_quantity, 0) < COALESCE(
                p.safety_stock_min,
                (SELECT safety_stock_min FROM "Products" WHERE product_id = p.product_id),
                10
            )
        """);

        // Add filters
        if (search != null && !search.isBlank()) {
            sql.append(" AND (LOWER(p.name) LIKE LOWER('%").append(search).append("%') ");
            sql.append(" OR LOWER(p.sku) LIKE LOWER('%").append(search).append("%') ");
            sql.append(" OR LOWER(p.barcode) LIKE LOWER('%").append(search).append("%'))");
        }
        
        if (categoryId != null) {
            sql.append(" AND c.cat_id = ").append(categoryId);
        }
        
        if (locationId != null) {
            sql.append(" AND sl.location_id = ").append(locationId);
        }
        
        sql.append(" ORDER BY (COALESCE(sl.on_hand_quantity, 0) * 1.0 / NULLIF(COALESCE(p.safety_stock_min, (SELECT safety_stock_min FROM \"Products\" WHERE product_id = p.product_id), 10), 0)) ASC");
        
        return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> new LowStockProductDto(
            rs.getInt("product_id"),
            rs.getString("product_name"),
            rs.getString("sku"),
            rs.getObject("category_id") != null ? rs.getInt("category_id") : null,
            rs.getString("category_name"),
            rs.getObject("location_id") != null ? rs.getInt("location_id") : null,
            rs.getString("location_name"),
            rs.getInt("current_stock"),
            rs.getInt("threshold"),
            rs.getInt("suggested_reorder_qty"),
            rs.getObject("supplier_id") != null ? rs.getInt("supplier_id") : null,
            rs.getString("supplier_name"),
            rs.getBoolean("has_open_request")
        ));
    }

    /**
     * Create a replenishment request for a low-stock product.
     * Checks for duplicate open requests before creating.
     */
    public ReplenishmentRequestDto createReplenishmentRequest(CreateReplenishmentRequest request) {
        // Validate product exists
        Integer productCount = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM products WHERE product_id = ?",
            Integer.class,
            request.productId()
        );
        
        if (productCount == null || productCount == 0) {
            throw new NotFoundException("Product not found: " + request.productId());
        }

        // Check for existing open request
        Integer existingCount = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*) FROM replenishment_request 
            WHERE product_id = ? 
            AND (? IS NULL OR req_loc_id = ?)
            AND CAST(status AS text) IN ('OPEN', 'DRAFT')
            """,
            Integer.class,
            request.productId(),
            request.locationId(),
            request.locationId()
        );
        
        if (existingCount != null && existingCount > 0) {
            throw new IllegalStateException("طلب توريد مفتوح موجود بالفعل لهذا المنتج");
        }

        // Validate location if provided
        if (request.locationId() != null) {
            Integer locationCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM location WHERE location_id = ?",
                Integer.class,
                request.locationId()
            );
            if (locationCount == null || locationCount == 0) {
                throw new NotFoundException("Location not found: " + request.locationId());
            }
        }

        // Insert the replenishment request
        jdbcTemplate.update(
            """
            INSERT INTO replenishment_request (product_id, req_loc_id, supplier_id, requested_qty, status, requested_date)
            VALUES (?, ?, ?, ?, CAST('OPEN' AS generic_status_t), ?)
            """,
            request.productId(),
            request.locationId(),
            request.supplierId(),
            request.requestedQty(),
            LocalDate.now()
        );

        // Get the created request
        Long id = jdbcTemplate.queryForObject(
            "SELECT rep_id FROM replenishment_request WHERE product_id = ? ORDER BY rep_id DESC LIMIT 1",
            Long.class,
            request.productId()
        );

        return getReplenishmentRequest(id);
    }

    /**
     * Get a replenishment request by ID.
     */
    @Transactional(readOnly = true)
    public ReplenishmentRequestDto getReplenishmentRequest(Long id) {
        return jdbcTemplate.queryForObject(
            """
            SELECT 
                rr.rep_id,
                rr.product_id,
                p.name AS product_name,
                rr.req_loc_id AS location_id,
                l.location_name,
                rr.supplier_id,
                s.supplier_name,
                rr.requested_qty,
                CAST(rr.status AS text) AS status,
                rr.requested_date
            FROM replenishment_request rr
            LEFT JOIN products p ON rr.product_id = p.product_id
            LEFT JOIN location l ON rr.req_loc_id = l.location_id
            LEFT JOIN "Supplier" s ON rr.supplier_id = s.supplier_id
            WHERE rr.rep_id = ?
            """,
            (rs, rowNum) -> new ReplenishmentRequestDto(
                rs.getLong("rep_id"),
                rs.getObject("product_id") != null ? rs.getInt("product_id") : null,
                rs.getString("product_name"),
                rs.getObject("location_id") != null ? rs.getInt("location_id") : null,
                rs.getString("location_name"),
                rs.getObject("supplier_id") != null ? rs.getInt("supplier_id") : null,
                rs.getString("supplier_name"),
                rs.getInt("requested_qty"),
                rs.getString("status"),
                rs.getObject("requested_date") != null ? rs.getDate("requested_date").toLocalDate() : null
            ),
            id
        );
    }

    /**
     * Check if a product has an open replenishment request.
     */
    @Transactional(readOnly = true)
    public boolean hasOpenRequest(Integer productId, Integer locationId) {
        Integer count = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*) FROM replenishment_request 
            WHERE product_id = ? 
            AND (? IS NULL OR req_loc_id = ?)
            AND CAST(status AS text) IN ('OPEN', 'DRAFT')
            """,
            Integer.class,
            productId,
            locationId,
            locationId
        );
        return count != null && count > 0;
    }
}

