package com.erp.purchases.service.warehouse;

import com.erp.purchases.dto.warehouse.ApproveRequestDTO;
import com.erp.purchases.dto.warehouse.WarehouseRequestDTO;
import com.erp.purchases.entity.RFQ;
import com.erp.purchases.entity.RFQItem;
import com.erp.purchases.entity.WarehouseRequest;
import com.erp.purchases.enums.WarehouseRequestStatus;
import com.erp.purchases.exception.ResourceNotFoundException;
import com.erp.purchases.repository.RFQRepository;
import com.erp.purchases.repository.RFQItemRepository;
import com.erp.purchases.repository.WarehouseRequestRepository;
import com.erp.shared.enums.RFQStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class WarehouseRequestService {

    private final WarehouseRequestRepository repository;
    private final RFQRepository rfqRepository;
    private final RFQItemRepository rfqItemRepository;
    private final JdbcTemplate jdbcTemplate;
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Transactional(readOnly = true)
    public List<WarehouseRequestDTO> getAllRequests() {
        // Use native query with JOIN to get product and location details
        String sql = """
            SELECT 
                wpo.id AS rep_id,
                wpo.warehouse_id,
                wpo.supplier_id,
                wpo.product_id,
                CAST(wpo.status AS text) as status,
                wpo.requested_qty,
                wpo.requested_date,
                p.name as product_name,
                COALESCE(p.sku, p.barcode) as product_sku,
                w.name as location_name,
                s.supplier_name
            FROM warehouse_purchase_order wpo
            LEFT JOIN products p ON wpo.product_id = p.product_id
            LEFT JOIN warehouse w ON wpo.warehouse_id = w.id
            LEFT JOIN "Supplier" s ON wpo.supplier_id = s.supplier_id
            ORDER BY wpo.id DESC
        """;
        
        return jdbcTemplate.query(sql, (rs, rowNum) -> {
            WarehouseRequestDTO dto = new WarehouseRequestDTO();
            dto.setId(rs.getLong("rep_id"));
            
            // Location details
            Integer locationId = rs.getObject("warehouse_id") != null ? rs.getInt("warehouse_id") : null;
            String locationName = rs.getString("location_name");
            dto.setLocationId(locationId);
            dto.setBranch(locationName != null ? locationName : (locationId != null ? "فرع " + locationId : "غير محدد"));
            dto.setLocation(locationName != null ? locationName : (locationId != null ? "الموقع " + locationId : "غير محدد"));
            
            // Product details
            java.util.UUID productId = rs.getObject("product_id") != null ? rs.getObject("product_id", java.util.UUID.class) : null;
            dto.setProductId(productId);
            dto.setProductName(rs.getString("product_name"));
            dto.setProductSku(rs.getString("product_sku"));
            
            // Quantity
            Integer requestedQty = rs.getObject("requested_qty") != null ? rs.getInt("requested_qty") : 0;
            dto.setRequestedQty(requestedQty);
            dto.setTotalItems(requestedQty); // For backwards compatibility
            
            // Supplier details
            Integer supplierId = rs.getObject("supplier_id") != null ? rs.getInt("supplier_id") : null;
            dto.setSupplierId(supplierId);
            dto.setSupplierName(rs.getString("supplier_name"));
            
            // Date
            java.sql.Date requestedDate = rs.getDate("requested_date");
            dto.setRequestDate(requestedDate != null 
                ? requestedDate.toLocalDate().format(DATE_FORMATTER) 
                : LocalDate.now().format(DATE_FORMATTER));
            
            // Default/computed fields
            dto.setRequestedBy("نظام المخزون"); // System-generated requests
            dto.setTotalValue("0.00");
            dto.setPriority("متوسط");
            
            // Map status
            String status = rs.getString("status");
            status = status != null ? status.toLowerCase() : "open";
            if (status.equals("open") || status.equals("draft")) {
                status = "pending";
            } else if (status.equals("approved")) {
                status = "approved";
            } else if (status.equals("rejected")) {
                status = "rejected";
            } else if (status.equals("closed") || status.equals("cancelled")) {
                status = "processing";
            }
            dto.setStatus(status);
            
            return dto;
        });
    }
    
    private WarehouseRequestDTO mapFromNativeResult(Object[] row) {
        WarehouseRequestDTO dto = new WarehouseRequestDTO();
        dto.setId(((Number) row[0]).longValue());
        
        Integer locationId = row[1] != null ? ((Number) row[1]).intValue() : null;
        dto.setLocationId(locationId);
        dto.setBranch("فرع " + (locationId != null ? locationId : "غير محدد"));
        dto.setLocation("الموقع " + (locationId != null ? locationId : "غير محدد"));
        dto.setRequestedBy("نظام المخزون");
        
        // Product ID
        java.util.UUID productId = row[3] != null ? (java.util.UUID) row[3] : null;
        dto.setProductId(productId);
        
        // Quantity
        Integer requestedQty = row[5] != null ? ((Number) row[5]).intValue() : 0;
        dto.setRequestedQty(requestedQty);
        dto.setTotalItems(requestedQty);
        
        if (row[6] != null) {
            if (row[6] instanceof Date) {
                dto.setRequestDate(((Date) row[6]).toLocalDate().format(DATE_FORMATTER));
            } else if (row[6] instanceof LocalDate) {
                dto.setRequestDate(((LocalDate) row[6]).format(DATE_FORMATTER));
            } else {
                dto.setRequestDate(LocalDate.now().format(DATE_FORMATTER));
            }
        } else {
            dto.setRequestDate(LocalDate.now().format(DATE_FORMATTER));
        }
        
        dto.setTotalValue("0.00");
        dto.setPriority("متوسط");
        
        // Map status
        String status = row[4] != null ? row[4].toString().toLowerCase() : "open";
        if (status.equals("open") || status.equals("draft")) {
            status = "pending";
        } else if (status.equals("approved")) {
            status = "approved";
        } else if (status.equals("rejected")) {
            status = "rejected";
        } else if (status.equals("closed") || status.equals("cancelled")) {
            status = "processing";
        }
        dto.setStatus(status);
        
        return dto;
    }

    @Transactional(readOnly = true)
    public WarehouseRequestDTO getRequestById(Long id) {
        WarehouseRequest request = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse request not found with id: " + id));
        return mapToDTO(request);
    }

    @Transactional
    public WarehouseRequestDTO approveRequest(Long id) {
        WarehouseRequest request = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse request not found with id: " + id));

        if (request.getStatus() != WarehouseRequestStatus.OPEN) {
            throw new IllegalStateException("Only open requests can be approved");
        }

        // Synchronize sequence first to avoid duplicate key errors
        rfqRepository.syncSequence();
        
        // Create RFQ when approving warehouse request using native SQL
        rfqRepository.insertRFQ(1L, LocalDate.now(), "DRAFT");
        Long rfqId = rfqRepository.getLastInsertedId();
        RFQ savedRFQ = rfqRepository.findById(rfqId)
                .orElseThrow(() -> new RuntimeException("Failed to create RFQ"));
        
        // Create RFQ item from warehouse request (FIX: was missing before!)
        if (request.getProductId() != null && request.getRequestedQty() != null) {
            RFQItem rfqItem = new RFQItem();
            rfqItem.setRfq(savedRFQ);
            rfqItem.setProductId(request.getProductId());
            rfqItem.setQty(request.getRequestedQty());
            rfqItemRepository.save(rfqItem);
            System.out.println("[DEBUG] Created RFQ item: productId=" + request.getProductId() + 
                             ", qty=" + request.getRequestedQty() + ", rfqId=" + rfqId);
        } else {
            System.out.println("[WARN] Warehouse request " + id + " has no product/quantity, RFQ created without items");
        }

        // Update warehouse request status to APPROVED using native query
        repository.updateStatusById(id, "APPROVED");

        // Fetch updated entity
        request = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse request not found with id: " + id));

        WarehouseRequestDTO dto = mapToDTO(request);
        // Add RFQ ID to the response so frontend knows it was created
        dto.setRfqId(rfqId);
        return dto;
    }

    @Transactional
    public WarehouseRequestDTO rejectRequest(Long id, ApproveRequestDTO rejectRequest) {
        WarehouseRequest request = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse request not found with id: " + id));

        if (request.getStatus() != WarehouseRequestStatus.OPEN) {
            throw new IllegalStateException("Only open requests can be rejected");
        }

        // Use native query to handle PostgreSQL enum casting
        repository.updateStatusById(id, "REJECTED");

        // Fetch updated entity
        request = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse request not found with id: " + id));
        return mapToDTO(request);
    }

    @Transactional
    public WarehouseRequestDTO convertToRFQ(Long id) {
        WarehouseRequest request = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse request not found with id: " + id));

        System.out.println("[DEBUG] Converting warehouse request " + id + " to RFQ");
        System.out.println("[DEBUG]   productId=" + request.getProductId() + 
                         ", qty=" + request.getRequestedQty() + 
                         ", warehouseId=" + request.getWarehouseId());

        if (request.getStatus() != WarehouseRequestStatus.OPEN) {
            throw new IllegalStateException("Only open requests can be converted to RFQ");
        }

        if (request.getProductId() == null || request.getRequestedQty() == null) {
            throw new IllegalStateException("Warehouse request must have product and quantity to convert to RFQ");
        }

        // Synchronize sequence first to avoid duplicate key errors
        rfqRepository.syncSequence();
        
        // Create RFQ using native query to handle enum casting
        rfqRepository.insertRFQ(1L, LocalDate.now(), "DRAFT");
        Long rfqId = rfqRepository.getLastInsertedId();
        RFQ savedRFQ = rfqRepository.findById(rfqId)
                .orElseThrow(() -> new RuntimeException("Failed to create RFQ"));
        
        System.out.println("[DEBUG] Created RFQ with id=" + rfqId);

        // Automatically assign all suppliers to the newly created RFQ
        List<Integer> allSupplierIds = jdbcTemplate.queryForList("SELECT supplier_id FROM \"Supplier\"", Integer.class);
        for (Integer supplierId : allSupplierIds) {
            if (supplierId != null) {
                rfqRepository.insertInvitedSupplier(rfqId, supplierId.longValue());
            }
        }

        // Create RFQ item from warehouse request
        RFQItem rfqItem = new RFQItem();
        rfqItem.setRfq(savedRFQ);
        rfqItem.setProductId(request.getProductId());
        rfqItem.setQty(request.getRequestedQty());
        RFQItem savedItem = rfqItemRepository.save(rfqItem);
        
        System.out.println("[DEBUG] Created RFQ item: id=" + savedItem.getRfqItemId() + 
                         ", productId=" + savedItem.getProductId() + 
                         ", qty=" + savedItem.getQty());

        // Update warehouse request status to APPROVED (request has been processed)
        repository.updateStatusById(id, "APPROVED");

        // Fetch updated entity
        request = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse request not found with id: " + id));

        WarehouseRequestDTO dto = mapToDTO(request);
        dto.setRfqId(savedRFQ.getRfqId());
        
        System.out.println("[DEBUG] Conversion complete. RFQ " + rfqId + " has 1 item");
        return dto;
    }

    private WarehouseRequestDTO mapToDTO(WarehouseRequest request) {
        WarehouseRequestDTO dto = new WarehouseRequestDTO();
        dto.setId(request.getId());
        
        // Location
        dto.setLocationId(request.getWarehouseId() != null ? request.getWarehouseId().intValue() : null);
        dto.setBranch("مستودع " + (request.getWarehouseId() != null ? request.getWarehouseId() : "الرئيسي"));
        dto.setLocation("مستودع " + (request.getWarehouseId() != null ? request.getWarehouseId() : "الرئيسي"));
        
        // Product
        dto.setProductId(request.getProductId());
        dto.setRequestedQty(request.getRequestedQty());
        dto.setTotalItems(request.getRequestedQty() != null ? request.getRequestedQty() : 0);
        
        // Supplier
        dto.setSupplierId(request.getSupplierId());
        
        dto.setRequestedBy("نظام المخزون");
        dto.setRequestDate(request.getRequestedDate() != null
                ? request.getRequestedDate().format(DATE_FORMATTER)
                : LocalDate.now().format(DATE_FORMATTER));
        dto.setTotalValue("0.00");
        dto.setPriority("متوسط");
        
        // Map enum status to frontend expected format
        String status = request.getStatus().name().toLowerCase();
        if (status.equals("open") || status.equals("draft")) {
            status = "pending";
        } else if (status.equals("approved")) {
            status = "approved";
        } else if (status.equals("rejected")) {
            status = "rejected";
        } else if (status.equals("closed") || status.equals("cancelled")) {
            status = "processing";
        }
        dto.setStatus(status);
        return dto;
    }
    
    /**
     * Get a single request with full product details using JDBC
     */
    @Transactional(readOnly = true)
    public WarehouseRequestDTO getRequestWithDetails(Long id) {
        String sql = """
            SELECT 
                wpo.id AS rep_id,
                wpo.warehouse_id,
                wpo.supplier_id,
                wpo.product_id,
                CAST(wpo.status AS text) as status,
                wpo.requested_qty,
                wpo.requested_date,
                p.name as product_name,
                COALESCE(p.sku, p.barcode) as product_sku,
                w.name as location_name,
                s.supplier_name
            FROM warehouse_purchase_order wpo
            LEFT JOIN products p ON wpo.product_id = p.product_id
            LEFT JOIN warehouse w ON wpo.warehouse_id = w.id
            LEFT JOIN "Supplier" s ON wpo.supplier_id = s.supplier_id
            WHERE wpo.id = ?
        """;
        
        return jdbcTemplate.queryForObject(sql, (rs, rowNum) -> {
            WarehouseRequestDTO dto = new WarehouseRequestDTO();
            dto.setId(rs.getLong("rep_id"));
            
            // Location details
            Integer locationId = rs.getObject("warehouse_id") != null ? rs.getInt("warehouse_id") : null;
            String locationName = rs.getString("location_name");
            dto.setLocationId(locationId);
            dto.setBranch(locationName != null ? locationName : (locationId != null ? "فرع " + locationId : "غير محدد"));
            dto.setLocation(locationName != null ? locationName : (locationId != null ? "الموقع " + locationId : "غير محدد"));
            
            // Product details
            java.util.UUID productId = rs.getObject("product_id") != null ? rs.getObject("product_id", java.util.UUID.class) : null;
            dto.setProductId(productId);
            dto.setProductName(rs.getString("product_name"));
            dto.setProductSku(rs.getString("product_sku"));
            
            // Quantity
            Integer requestedQty = rs.getObject("requested_qty") != null ? rs.getInt("requested_qty") : 0;
            dto.setRequestedQty(requestedQty);
            dto.setTotalItems(requestedQty);
            
            // Supplier details
            Integer supplierId = rs.getObject("supplier_id") != null ? rs.getInt("supplier_id") : null;
            dto.setSupplierId(supplierId);
            dto.setSupplierName(rs.getString("supplier_name"));
            
            // Date
            java.sql.Date requestedDate = rs.getDate("requested_date");
            dto.setRequestDate(requestedDate != null 
                ? requestedDate.toLocalDate().format(DATE_FORMATTER) 
                : LocalDate.now().format(DATE_FORMATTER));
            
            // Default fields
            dto.setRequestedBy("نظام المخزون");
            dto.setTotalValue("0.00");
            dto.setPriority("متوسط");
            
            // Map status
            String status = rs.getString("status");
            status = status != null ? status.toLowerCase() : "open";
            if (status.equals("open") || status.equals("draft")) {
                status = "pending";
            } else if (status.equals("approved")) {
                status = "approved";
            } else if (status.equals("rejected")) {
                status = "rejected";
            } else if (status.equals("closed") || status.equals("cancelled")) {
                status = "processing";
            }
            dto.setStatus(status);
            
            return dto;
        }, id);
    }
}
