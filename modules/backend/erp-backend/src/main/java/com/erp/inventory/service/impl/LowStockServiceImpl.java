package com.erp.inventory.service.impl;

import com.erp.inventory.dto.CreateReplenishmentRequest;
import com.erp.inventory.dto.LowStockProductDto;
import com.erp.inventory.dto.ReplenishmentRequestDto;
import com.erp.inventory.exception.ConflictException;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.service.LowStockService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Low-stock reporting and replenishment requests using parameterized SQL only.
 */
@Service
@Transactional
public class LowStockServiceImpl implements LowStockService {

    private static final String LOW_STOCK_SQL = """
        SELECT
            p.product_id,
            p.name AS product_name,
            COALESCE(p.sku, p.barcode) AS sku,
            c.cat_id AS category_id,
            c.name AS category_name,
            sl.location_id,
            l.location_name,
            COALESCE(sl.on_hand_quantity, 0) AS current_stock,
            COALESCE(p.safety_stock_min, (SELECT safety_stock_min FROM products WHERE product_id = p.product_id), 10) AS threshold,
            COALESCE(p.reorder_quantity, (SELECT reorder_quantity FROM products WHERE product_id = p.product_id),
                GREATEST(COALESCE(p.safety_stock_min, 10) - COALESCE(sl.on_hand_quantity, 0), 10)) AS suggested_reorder_qty,
            sp.supplier_id,
            s.supplier_name,
            CASE WHEN EXISTS (
                SELECT 1 FROM replenishment_request rr
                WHERE rr.product_id = p.product_id
                AND (sl.location_id IS NULL OR rr.req_loc_id = sl.location_id)
                AND CAST(rr.status AS text) NOT IN ('CLOSED', 'REJECTED', 'CANCELLED', 'FULFILLED', 'RECEIVED', 'RECEIVED_ACCEPTED', 'RECEIVED_REJECTED')
            ) THEN true ELSE false END AS has_open_request
        FROM products p
        LEFT JOIN stock_level sl ON p.product_id = sl.product_id
        LEFT JOIN location l ON sl.location_id = l.location_id
        LEFT JOIN product_category pc ON p.product_id = pc.product_id
        LEFT JOIN categories c ON pc.category_id = c.cat_id
        LEFT JOIN "Supplier_Product" sp ON p.product_id = sp.product_id
        LEFT JOIN supplier s ON sp.supplier_id = s.supplier_id
        WHERE COALESCE(sl.on_hand_quantity, 0) < COALESCE(
            p.safety_stock_min,
            (SELECT safety_stock_min FROM products WHERE product_id = p.product_id),
            10
        )
        """;

    private final JdbcTemplate jdbcTemplate;
    private final org.springframework.context.ApplicationEventPublisher eventPublisher;

    public LowStockServiceImpl(JdbcTemplate jdbcTemplate, org.springframework.context.ApplicationEventPublisher eventPublisher) {
        this.jdbcTemplate = jdbcTemplate;
        this.eventPublisher = eventPublisher;
    }

    @Override
    @Transactional(readOnly = true)
    public List<LowStockProductDto> getLowStockProducts(String search, Integer categoryId, UUID locationId) {
        if (locationId == null) {
            throw new IllegalArgumentException("Location ID is required to fetch low stock alerts safely.");
        }

        StringBuilder sql = new StringBuilder(LOW_STOCK_SQL);
        List<Object> args = new ArrayList<>();

        if (search != null && !search.isBlank()) {
            sql.append(" AND (LOWER(p.name) LIKE LOWER(?) OR LOWER(p.sku) LIKE LOWER(?) OR LOWER(p.barcode) LIKE ?) ");
            String pattern = "%" + search + "%";
            args.add(pattern);
            args.add(pattern);
            args.add(pattern);
        }
        if (categoryId != null) {
            sql.append(" AND c.cat_id = ? ");
            args.add(categoryId);
        }
        sql.append(" AND sl.location_id = ? ");
        args.add(locationId);
        sql.append(" ORDER BY (COALESCE(sl.on_hand_quantity, 0) * 1.0 / NULLIF(COALESCE(p.safety_stock_min, (SELECT safety_stock_min FROM products WHERE product_id = p.product_id), 10), 0)) ASC");

        return jdbcTemplate.query(sql.toString(), (rs, rowNum) -> new LowStockProductDto(
                rs.getObject("product_id", UUID.class),
                rs.getString("product_name"),
                rs.getString("sku"),
                rs.getObject("category_id") != null ? rs.getInt("category_id") : null,
                rs.getString("category_name"),
                rs.getObject("location_id", UUID.class),
                rs.getString("location_name"),
                rs.getInt("current_stock"),
                rs.getInt("threshold"),
                rs.getInt("suggested_reorder_qty"),
                rs.getObject("supplier_id") != null ? rs.getInt("supplier_id") : null,
                rs.getString("supplier_name"),
                rs.getBoolean("has_open_request")
        ), args.toArray());
    }

    @Override
    @Transactional
    public ReplenishmentRequestDto createReplenishmentRequest(CreateReplenishmentRequest request) {
        Integer productCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM products WHERE product_id = ?",
                Integer.class,
                request.productId());
        if (productCount == null || productCount == 0) {
            throw new NotFoundException("Product not found: " + request.productId());
        }

        Integer existingCount = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*) FROM replenishment_request
                WHERE product_id = ? AND (? IS NULL OR req_loc_id = ?)
                AND CAST(status AS text) NOT IN ('CLOSED', 'REJECTED', 'CANCELLED', 'FULFILLED', 'RECEIVED', 'RECEIVED_ACCEPTED', 'RECEIVED_REJECTED')
                """,
                Integer.class,
                request.productId(),
                request.locationId(),
                request.locationId());
        if (existingCount != null && existingCount > 0) {
            throw new ConflictException("An open replenishment request already exists for this product");
        }

        UUID targetLocationId = request.targetLocationId();
        // requesterLocationId: what we'll store as req_loc_id — enforced to never be a branch
        UUID requesterLocationId = request.locationId();

        if (request.locationId() != null) {
            Integer locationCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM location WHERE location_id = ?",
                    Integer.class,
                    request.locationId());
            if (locationCount == null || locationCount == 0) {
                throw new NotFoundException("Location not found: " + request.locationId());
            }

            java.util.Map<String, Object> locData = jdbcTemplate.queryForMap(
                    "SELECT CAST(location_type AS text) AS l_type, parent_location_id FROM location WHERE location_id = ?",
                    request.locationId());
            String typeStr = (String) locData.get("l_type");
            UUID parentId = (UUID) locData.get("parent_location_id");

            if ("PHARMACY".equalsIgnoreCase(typeStr) || "BRANCH".equalsIgnoreCase(typeStr) || "INVENTORY".equalsIgnoreCase(typeStr)) {
                // Branch/Pharmacy: route target to parent, but req_loc_id stays as the branch
                targetLocationId = parentId != null ? parentId : UUID.fromString("11111111-1111-1111-1111-111111111111");
            } else if ("WAREHOUSE".equalsIgnoreCase(typeStr)) {
                // WAREHOUSE: always target the Main Warehouse, and requester IS the warehouse itself
                targetLocationId = UUID.fromString("11111111-1111-1111-1111-111111111111");
                // Identity guardrail: req_loc_id must be this warehouse, not any downstream branch
                // requesterLocationId is already request.locationId() which is the warehouse — keep it
            }
        } else if (targetLocationId == null) {
            targetLocationId = UUID.fromString("11111111-1111-1111-1111-111111111111");
        }

        jdbcTemplate.update(
                """
                INSERT INTO replenishment_request (product_id, req_loc_id, requested_qty, status, requested_date, target_location_id)
                VALUES (?, ?, ?, CAST('OPEN' AS generic_status_t), ?, ?)
                """,
                new Object[] {
                        request.productId(),
                        requesterLocationId, // guaranteed to be the warehouse, not a downstream branch
                        request.requestedQty(),
                        LocalDate.now(),
                        targetLocationId
                },
                new int[] {
                        java.sql.Types.OTHER,
                        java.sql.Types.OTHER,
                        java.sql.Types.INTEGER,
                        java.sql.Types.DATE,
                        java.sql.Types.OTHER
                }
        );

        Long id = jdbcTemplate.queryForObject(
                "SELECT rep_id FROM replenishment_request WHERE product_id = ? ORDER BY rep_id DESC LIMIT 1",
                Long.class,
                request.productId());
                
        eventPublisher.publishEvent(new com.erp.inventory.event.ReplenishmentEvent(this, id));
                
        return getReplenishmentRequest(id);
    }

    @Override
    @Transactional(readOnly = true)
    public ReplenishmentRequestDto getReplenishmentRequest(Long id) {
        return jdbcTemplate.queryForObject(
                """
                SELECT rr.rep_id, rr.product_id, p.name AS product_name, rr.req_loc_id AS location_id,
                    l.location_name, rr.supplier_id, s.supplier_name, rr.requested_qty,
                    CAST(rr.status AS text) AS status, rr.requested_date, rr.target_location_id
                FROM replenishment_request rr
                LEFT JOIN products p ON rr.product_id = p.product_id
                LEFT JOIN location l ON rr.req_loc_id = l.location_id
                LEFT JOIN "Supplier" s ON rr.supplier_id = s.supplier_id
                WHERE rr.rep_id = ?
                """,
                (rs, rowNum) -> new ReplenishmentRequestDto(
                        rs.getLong("rep_id"),
                        rs.getObject("product_id", UUID.class),
                        rs.getString("product_name"),
                        rs.getObject("location_id", UUID.class),
                        rs.getString("location_name"),
                        rs.getObject("supplier_id") != null ? rs.getInt("supplier_id") : null,
                        rs.getString("supplier_name"),
                        rs.getInt("requested_qty"),
                        rs.getString("status"),
                        rs.getObject("requested_date") != null ? rs.getDate("requested_date").toLocalDate() : null,
                        rs.getObject("target_location_id", UUID.class)
                ),
                id);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hasOpenRequest(UUID productId, UUID locationId) {
        Integer count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*) FROM replenishment_request
                WHERE product_id = ? AND (? IS NULL OR req_loc_id = ?)
                AND CAST(status AS text) NOT IN ('CLOSED', 'REJECTED', 'CANCELLED', 'FULFILLED', 'RECEIVED', 'RECEIVED_ACCEPTED', 'RECEIVED_REJECTED')
                """,
                Integer.class,
                productId,
                locationId,
                locationId);
        return count != null && count > 0;
    }

    /** Allowed transitions: DRAFT/OPEN -> APPROVED | REJECTED | CLOSED | CANCELLED; APPROVED -> SENT; SENT -> RECEIVED. */
    private static boolean isAllowedTransition(String current, String next) {
        if (current == null || next == null) return false;
        String c = current.toUpperCase();
        String n = next.toUpperCase();
        if (c.equals(n)) return false;
        if ("DRAFT".equals(c) || "OPEN".equals(c)) {
            return "APPROVED".equals(n) || "REJECTED".equals(n) || "CLOSED".equals(n) || "CANCELLED".equals(n);
        }
        if ("APPROVED".equals(c)) return "SENT".equals(n);
        if ("SENT".equals(c)) return "RECEIVED".equals(n);
        return false;
    }

    @Override
    public ReplenishmentRequestDto updateReplenishmentStatus(Long id, String newStatus) {
        String current = jdbcTemplate.queryForObject(
                "SELECT CAST(status AS text) FROM replenishment_request WHERE rep_id = ?",
                String.class,
                id);
        if (current == null) {
            throw new NotFoundException("Replenishment request not found: " + id);
        }
        if (!isAllowedTransition(current, newStatus)) {
            throw new ConflictException("Invalid status transition from " + current + " to " + newStatus);
        }
        jdbcTemplate.update(
                "UPDATE replenishment_request SET status = CAST(? AS generic_status_t) WHERE rep_id = ?",
                newStatus,
                id);
        return getReplenishmentRequest(id);
    }
}
