package com.erp.purchases.service.po;

import com.erp.inventory.repository.ProductRepository;
import com.erp.purchases.dto.po.PurchaseOrderDTO;
import com.erp.purchases.dto.po.PurchaseOrderItemDTO;
import com.erp.purchases.entity.PurchaseOrder;
import com.erp.purchases.entity.PurchaseOrderItem;
import com.erp.purchases.entity.RFQQuotation;
import com.erp.purchases.enums.PurchaseOrderStatus;
import com.erp.purchases.exception.ResourceNotFoundException;
import com.erp.purchases.repository.PurchaseOrderRepository;
import com.erp.purchases.repository.PurchaseOrderItemRepository;
import com.erp.purchases.repository.RFQQuotationRepository;
import com.erp.shared.entity.Supplier;
import com.erp.purchases.dto.po.POReceiptDTO;
import com.erp.purchases.dto.po.PurchaseOrderRequestDTO;
import com.erp.purchases.dto.po.PurchaseOrderItemRequestDTO;
import com.erp.pos.service.InventoryIntegrationService;
import com.erp.odoo.service.VendorBillSyncService;
import com.erp.purchases.repository.SupplierRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PurchaseOrderService {

    private static final Logger logger = LoggerFactory.getLogger(PurchaseOrderService.class);

    private final PurchaseOrderRepository purchaseOrderRepository;
    private final PurchaseOrderItemRepository purchaseOrderItemRepository;
    private final ProductRepository productRepository;
    private final SupplierRepository supplierRepository;
    private final RFQQuotationRepository rfqQuotationRepository;
    private final InventoryIntegrationService inventoryIntegrationService;
    private final VendorBillSyncService vendorBillSyncService;
    private final com.erp.warehouse.repo.WarehouseRepository warehouseRepository;
    private final com.erp.warehouse.service.GoodsReceiptService goodsReceiptService;

    @Transactional(readOnly = true)
    public List<PurchaseOrderDTO> getReturnedPOs() {
        return purchaseOrderRepository.findByStatus(PurchaseOrderStatus.RETURNED_TO_SUPPLIER)
                .stream()
                .map(po -> getPurchaseOrderById(po.getPoId()))
                .collect(Collectors.toList());
    }

    @Transactional
    public PurchaseOrderDTO createDraftPO(PurchaseOrderRequestDTO request) {
        PurchaseOrder po = new PurchaseOrder();
        po.setSupplierId(request.getSupplierId());
        po.setRfqId(request.getRfqId());
        po.setStatus(PurchaseOrderStatus.PENDING);
        po.setOrderDate(LocalDate.now());
        
        PurchaseOrder savedPo = purchaseOrderRepository.save(po);
        
        int totalAmount = 0;
        List<PurchaseOrderItem> savedItems = new ArrayList<>();
        if (request.getItems() != null) {
            for (PurchaseOrderItemRequestDTO itemDto : request.getItems()) {
                PurchaseOrderItem item = new PurchaseOrderItem();
                item.setPoId(savedPo.getPoId());
                item.setProductId(itemDto.getProductId());
                item.setQuantity(itemDto.getQuantity());
                item.setUnitPrice(itemDto.getUnitPrice());
                item.setDiscount(itemDto.getDiscount());
                item.setOdooTaxIds(itemDto.getOdooTaxIds());
                
                if (itemDto.getUnitPrice() != null && itemDto.getQuantity() != null) {
                    totalAmount += (itemDto.getUnitPrice() * itemDto.getQuantity());
                }
                
                savedItems.add(purchaseOrderItemRepository.save(item));
            }
        }
        
        savedPo.setTotalAmount(totalAmount);
        savedPo.setLines(savedItems); // Transient lines for sync if needed
        
        return mapToDTO(purchaseOrderRepository.save(savedPo));
    }

    @Transactional
    public PurchaseOrderDTO receivePO(Long id, POReceiptDTO receipt) {
        PurchaseOrder po = purchaseOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase Order not found with id: " + id));
        
        if (po.getStatus() != PurchaseOrderStatus.APPROVED) {
            throw new IllegalStateException("Only APPROVED purchase orders can be received");
        }
        
        // 1. Update Inventory
        inventoryIntegrationService.addBatchesFromReceipt(receipt.getItems(), receipt.getLocationId());
        
        // 2. Update PO status
        purchaseOrderRepository.updateStatusById(id, "COMPLETED");
        
        // 3. Sync with Odoo asynchronously
        po.setStatus(PurchaseOrderStatus.COMPLETED);
        po.setLines(purchaseOrderItemRepository.findByPoId(po.getPoId())); // Ensure lines are loaded
        vendorBillSyncService.createVendorBillInOdoo(po);
        
        return mapToDTO(purchaseOrderRepository.findById(id).orElseThrow());
    }


    @Transactional(readOnly = true)
    public List<PurchaseOrderDTO> getAllPurchaseOrders() {
        List<PurchaseOrder> pos = purchaseOrderRepository.findAll();
        return pos.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<PurchaseOrderDTO> getReceivablePurchaseOrders() {
        return purchaseOrderRepository.findAll().stream()
                .filter(po -> po.getStatus() == PurchaseOrderStatus.APPROVED
                        || po.getStatus() == PurchaseOrderStatus.COMPLETED)
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public PurchaseOrderDTO getPurchaseOrderById(Long id) {
        PurchaseOrder po = purchaseOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase Order not found with id: " + id));
        return mapToDTO(po);
    }

    @Transactional
    public PurchaseOrderDTO approvePurchaseOrder(Long id) {
        PurchaseOrder po = purchaseOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase Order not found with id: " + id));
        
        if (po.getStatus() != PurchaseOrderStatus.PENDING) {
            throw new IllegalStateException("Only PENDING purchase orders can be approved");
        }
        
        // Use native query for PostgreSQL enum type (APPROVED maps to "APPROVED" in DB)
        purchaseOrderRepository.updateStatusById(id, "APPROVED");
        
        // Auto-create GoodsReceipt for Main Warehouse
        warehouseRepository.findByIsMainWarehouseTrue().ifPresent(wh -> {
            Long requestedBy = po.getRequestedBy() != null ? po.getRequestedBy().longValue() : null;
            goodsReceiptService.createReceipt(id, wh.getId(), requestedBy);
        });

        // Fetch updated PO
        PurchaseOrder saved = purchaseOrderRepository.findById(id).orElse(po);
        return mapToDTO(saved);
    }

    @Transactional
    public PurchaseOrderDTO cancelPurchaseOrder(Long id) {
        PurchaseOrder po = purchaseOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase Order not found with id: " + id));
        
        if (po.getStatus() != PurchaseOrderStatus.PENDING) {
            throw new IllegalStateException("Only PENDING purchase orders can be cancelled");
        }
        
        // Use native query for PostgreSQL enum type (CANCELLED maps to "CANCELLED" in DB)
        purchaseOrderRepository.updateStatusById(id, "CANCELLED");
        
        // Fetch updated PO
        PurchaseOrder saved = purchaseOrderRepository.findById(id).orElse(po);
        return mapToDTO(saved);
    }

    @Transactional
    public PurchaseOrderDTO handleSupplierReturnResponse(Long poId, String outcome) {
        PurchaseOrder po = purchaseOrderRepository.findById(poId)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase Order not found with id: " + poId));
        
        if (po.getStatus() != PurchaseOrderStatus.RETURNED_TO_SUPPLIER) {
            throw new IllegalStateException("Only RETURNED_TO_SUPPLIER POs can receive supplier return response");
        }

        switch (outcome) {
            case "ACCEPTED":
                po.setStatus(PurchaseOrderStatus.RETURN_ACCEPTED);
                break;
            case "REPLACEMENT":
                po.setStatus(PurchaseOrderStatus.AWAITING_REPLACEMENT);
                break;
            case "REJECTED":
                po.setStatus(PurchaseOrderStatus.VENDOR_REJECTED_RETURN);
                break;
            default:
                throw new IllegalArgumentException("Unknown outcome: " + outcome);
        }

        purchaseOrderRepository.save(po);
        return getPurchaseOrderById(poId);
    }

    private PurchaseOrderDTO mapToDTO(PurchaseOrder po) {
        PurchaseOrderDTO dto = new PurchaseOrderDTO();
        
        // Basic fields
        dto.setPoId(po.getPoId());
        // po_number is already stored as string (e.g., "PO-1001")
        dto.setPoNumber(po.getPoNumber() != null ? po.getPoNumber() : "PO-" + String.format("%04d", po.getPoId()));
        dto.setOrderDate(po.getOrderDate());
        dto.setExpectedDate(po.getExpectedDate());
        dto.setTotalAmount(po.getTotalAmount() != null ? po.getTotalAmount() : 0);
        dto.setStatus(po.getStatus() != null ? po.getStatus().name() : "PENDING");
        
        // RFQ relationship
        dto.setRfqId(po.getRfqId());
        
        // Alias for frontend compatibility
        dto.setCreatedDate(po.getOrderDate());
        
        // Related entities
        dto.setSupplierId(po.getSupplierId());
        dto.setRequestedBy(po.getRequestedBy());
        
        // Fetch supplier name
        String supplierName = null;
        
        // First try to get from supplier table by ID
        if (po.getSupplierId() != null) {
            supplierName = supplierRepository.findById(po.getSupplierId().longValue())
                    .map(Supplier::getSupplierName)
                    .orElse(null);
        }
        
        // If no supplier ID or supplier not found, try to get from linked RFQ quotation
        if (supplierName == null && po.getRfqId() != null) {
            List<RFQQuotation> quotations = rfqQuotationRepository.findByRfq_RfqId(po.getRfqId());
            if (!quotations.isEmpty()) {
                // Get the first quotation's supplier name (usually the selected one)
                RFQQuotation quotation = quotations.get(0);
                supplierName = quotation.getSupplierName();
                logger.debug("Got supplier name '{}' from RFQ quotation for PO {}", supplierName, po.getPoId());
            }
        }
        
        dto.setSupplierName(supplierName != null ? supplierName : "غير محدد");
        
        // Set requested by name (placeholder - would need UserRepository)
        if (po.getRequestedBy() != null) {
            dto.setRequestedByName("User " + po.getRequestedBy());
        } else {
            dto.setRequestedByName("User N/A");
        }
        
        // Load PO items with product details
        List<PurchaseOrderItemDTO> itemDTOs = loadPOItems(po.getPoId());
        dto.setItems(itemDTOs);
        dto.setItemsCount(itemDTOs.size());
        
        // Calculate totals from items
        calculateTotals(dto, itemDTOs);
        
        // Calculate delivery time and status
        calculateDeliveryMetrics(dto, po);
        
        // Set action flags
        setActionFlags(dto, po);
        
        return dto;
    }
    
    /**
     * Load PO items with product details
     */
    private List<PurchaseOrderItemDTO> loadPOItems(Long poId) {
        List<PurchaseOrderItem> items = purchaseOrderItemRepository.findByPoId(poId);
        List<PurchaseOrderItemDTO> itemDTOs = new ArrayList<>();
        
        for (PurchaseOrderItem item : items) {
            PurchaseOrderItemDTO itemDTO = new PurchaseOrderItemDTO();
            itemDTO.setLineId(item.getLineId());
            itemDTO.setPoId(item.getPoId());
            itemDTO.setProductId(item.getProductId());
            itemDTO.setQuantity(item.getQuantity());
            
            // Convert unit price from integer to BigDecimal
            BigDecimal unitPrice = item.getUnitPrice() != null 
                    ? BigDecimal.valueOf(item.getUnitPrice()) 
                    : BigDecimal.ZERO;
            itemDTO.setUnitPrice(unitPrice);
            
            itemDTO.setDiscount(item.getDiscount() != null ? item.getDiscount() : BigDecimal.ZERO);
            
            // Calculate line total
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(item.getQuantity() != null ? item.getQuantity() : 0));
            if (item.getDiscount() != null) {
                lineTotal = lineTotal.subtract(item.getDiscount());
            }
            itemDTO.setLineTotal(lineTotal);
            
            // Fetch product details
            if (item.getProductId() != null) {
                productRepository.findById(item.getProductId()).ifPresentOrElse(
                    product -> {
                        itemDTO.setProductName(product.getName());
                        itemDTO.setProductSku(product.getSku());
                    },
                    () -> {
                        itemDTO.setProductName("منتج غير معروف"); // "Unknown product"
                        itemDTO.setProductSku(null);
                    }
                );
            } else {
                itemDTO.setProductName("منتج غير معروف");
            }
            
            itemDTOs.add(itemDTO);
        }
        
        return itemDTOs;
    }
    
    /**
     * Calculate totals from items
     */
    private void calculateTotals(PurchaseOrderDTO dto, List<PurchaseOrderItemDTO> items) {
        BigDecimal subtotal = items.stream()
                .map(item -> item.getLineTotal() != null ? item.getLineTotal() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        dto.setSubtotal(subtotal);
        dto.setTax(BigDecimal.ZERO); // Tax calculation could be added if needed
        dto.setGrandTotal(subtotal);
        dto.setCurrency("EGP"); // Default currency
        
        // If header has total_amount but no items, use header value
        if (items.isEmpty() && dto.getTotalAmount() != null && dto.getTotalAmount() > 0) {
            dto.setGrandTotal(BigDecimal.valueOf(dto.getTotalAmount()));
            dto.setSubtotal(BigDecimal.valueOf(dto.getTotalAmount()));
        }
    }

    private void calculateDeliveryMetrics(PurchaseOrderDTO dto, PurchaseOrder po) {
        LocalDate today = LocalDate.now();
        PurchaseOrderStatus status = po.getStatus();
        
        // Only calculate delivery time for APPROVED, CONVERTED, or COMPLETED orders
        if (status == PurchaseOrderStatus.APPROVED || 
            status == PurchaseOrderStatus.CONVERTED || 
            status == PurchaseOrderStatus.COMPLETED) {
            
            if (po.getOrderDate() != null && po.getExpectedDate() != null) {
                // Calculate total delivery time (expected_date - order_date)
                long deliveryTime = ChronoUnit.DAYS.between(po.getOrderDate(), po.getExpectedDate());
                dto.setDeliveryTimeDays((int) deliveryTime);
                
                // Calculate delivery status
                if (status == PurchaseOrderStatus.COMPLETED) {
                    dto.setDeliveryStatus("Completed");
                } else if (status == PurchaseOrderStatus.CONVERTED) {
                    dto.setDeliveryStatus("In Progress");
                } else {
                    // For APPROVED status, check if on time, delayed, or due today
                    long daysUntilDue = ChronoUnit.DAYS.between(today, po.getExpectedDate());
                    
                    if (daysUntilDue > 0) {
                        dto.setDeliveryStatus("On Time");
                        dto.setDaysRemaining((int) daysUntilDue);
                    } else if (daysUntilDue == 0) {
                        dto.setDeliveryStatus("Due Today");
                        dto.setDaysRemaining(0);
                    } else {
                        dto.setDeliveryStatus("Delayed");
                        dto.setDaysDelayed((int) Math.abs(daysUntilDue));
                    }
                }
            } else {
                dto.setDeliveryStatus("N/A");
            }
        } else if (status == PurchaseOrderStatus.PENDING) {
            dto.setDeliveryStatus("N/A");
            dto.setDeliveryTimeDays(null);
        } else if (status == PurchaseOrderStatus.CANCELLED) {
            dto.setDeliveryStatus("Cancelled");
            dto.setDeliveryTimeDays(null);
        }
    }

    private void setActionFlags(PurchaseOrderDTO dto, PurchaseOrder po) {
        PurchaseOrderStatus status = po.getStatus();
        
        dto.setCanApprove(status == PurchaseOrderStatus.PENDING);
        dto.setCanCancel(status == PurchaseOrderStatus.PENDING);
        dto.setIsLocked(status == PurchaseOrderStatus.COMPLETED || 
                       status == PurchaseOrderStatus.CONVERTED || 
                       status == PurchaseOrderStatus.CANCELLED);
    }
}

