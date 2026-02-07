package com.erp.purchases.service.rfq;

import com.erp.inventory.entity.Product;
import com.erp.inventory.repository.ProductRepository;
import com.erp.purchases.dto.rfq.*;
import com.erp.purchases.entity.*;
import com.erp.purchases.enums.PurchaseOrderStatus;
import com.erp.purchases.exception.BusinessException;
import com.erp.purchases.exception.ResourceNotFoundException;
import com.erp.purchases.repository.RFQRepository;
import com.erp.purchases.repository.RFQItemRepository;
import com.erp.purchases.repository.RFQQuotationRepository;
import com.erp.purchases.repository.SupplierRepository;
import com.erp.purchases.repository.PurchaseOrderRepository;
import com.erp.purchases.repository.PurchaseOrderItemRepository;
import com.erp.shared.entity.Supplier;
import com.erp.shared.enums.RFQStatus;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RFQService {

    private static final Logger logger = LoggerFactory.getLogger(RFQService.class);

    private final RFQRepository rfqRepository;
    private final RFQItemRepository rfqItemRepository;
    private final RFQQuotationRepository rfqQuotationRepository;
    private final ProductRepository productRepository;
    private final SupplierRepository supplierRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final PurchaseOrderItemRepository purchaseOrderItemRepository;
    
    // Arabic status mapping
    private static final Map<String, String> STATUS_ARABIC = Map.of(
            "DRAFT", "مسودة",
            "PENDING_APPROVAL", "في الانتظار",
            "QUOTED", "تم استلام عروض",
            "CONVERTED", "تم التحويل",
            "OPEN", "مفتوح",
            "APPROVED", "معتمد",
            "CLOSED", "مغلق",
            "CANCELLED", "ملغي"
    );

    @Transactional
    public RFQDTO createRFQ(CreateRFQRequest request) {
        // Use native query for INSERT to handle PostgreSQL enum type (generic_status_t)
        LocalDate createdDate = LocalDate.now();
        rfqRepository.insertRFQ(request.getUserId(), createdDate, "DRAFT");

        // Get the newly created RFQ
        Long newRfqId = rfqRepository.getLastInsertedId();
        RFQ saved = rfqRepository.findById(newRfqId)
                .orElseThrow(() -> new RuntimeException("Failed to retrieve newly created RFQ"));
        
        return mapToDTO(saved);
    }

    @Transactional(readOnly = true)
    public List<RFQDTO> getAllRFQs() {
        return rfqRepository.findAll().stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public RFQDTO getRFQById(Long id) {
        RFQ rfq = rfqRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ not found with id: " + id));
        return mapToDTO(rfq);
    }

    @Transactional
    public RFQItemDTO addItemToRFQ(Long rfqId, RFQItemCreateRequest request) {
        RFQ rfq = rfqRepository.findById(rfqId)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ not found with id: " + rfqId));

        // Business Rule: Product cannot be duplicated inside same RFQ
        if (rfqItemRepository.existsByRfq_RfqIdAndProductId(rfqId, request.getProductId().intValue())) {
            throw new BusinessException("Product with ID " + request.getProductId() +
                    " already exists in this RFQ");
        }

        RFQItem item = new RFQItem();
        item.setRfq(rfq);
        item.setProductId(request.getProductId().intValue());
        item.setQty(request.getQty());

        RFQItem saved = rfqItemRepository.save(item);

        // Business Rule: Status changes to PENDING_APPROVAL after items added
        // Use native query for PostgreSQL enum type (PENDING_APPROVAL → "OPEN" in DB)
        if (rfq.getStatus() == RFQStatus.DRAFT) {
            rfqRepository.updateStatusById(rfqId, "OPEN");
        }

        return mapItemToDTO(saved);
    }

    @Transactional
    public RFQItemDTO updateRFQItem(Long itemId, RFQItemUpdateRequest request) {
        RFQItem item = rfqItemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ item not found with id: " + itemId));

        if (request.getQty() != null) {
            item.setQty(request.getQty());
        }

        RFQItem updated = rfqItemRepository.save(item);
        return mapItemToDTO(updated);
    }

    @Transactional
    public void deleteRFQItem(Long itemId) {
        RFQItem item = rfqItemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ item not found with id: " + itemId));

        RFQ rfq = item.getRfq();
        rfqItemRepository.delete(item);

        // If no items left, revert to DRAFT status using native query for PostgreSQL enum
        List<RFQItem> remainingItems = rfqItemRepository.findByRfq_RfqId(rfq.getRfqId());
        if (remainingItems.isEmpty() && rfq.getStatus() == RFQStatus.PENDING_APPROVAL) {
            rfqRepository.updateStatusById(rfq.getRfqId(), "DRAFT");
        }
    }

    @Transactional
    public PODTO convertRFQToPO(Long rfqId) {
        RFQ rfq = rfqRepository.findById(rfqId)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ not found with id: " + rfqId));

        // Business Rule: RFQ must have at least 1 item before conversion to PO
        List<RFQItem> items = rfqItemRepository.findByRfq_RfqId(rfqId);
        if (items.isEmpty()) {
            throw new BusinessException("لا يمكن التحويل - يجب إضافة صنف واحد على الأقل");
        }

        // Business Rule: Check if already converted
        if (rfq.getStatus() == RFQStatus.CONVERTED) {
            throw new BusinessException("تم تحويل هذا الطلب مسبقاً إلى أمر شراء");
        }

        // Business Rule: Must have at least one supplier response (quotation)
        List<RFQQuotation> quotations = rfqQuotationRepository.findByRfq_RfqId(rfqId);
        if (quotations.isEmpty()) {
            logger.warn("Attempted to convert RFQ {} to PO without supplier response", rfqId);
            throw new BusinessException("لا يمكن التحويل لأمر شراء قبل استلام رد مورد واحد على الأقل - يرجى رفع عرض سعر المورد (PDF) أولاً");
        }

        // Get the best quotation (lowest grand_total)
        RFQQuotation bestQuotation = quotations.stream()
                .filter(q -> q.getGrandTotal() != null && q.getGrandTotal().compareTo(BigDecimal.ZERO) > 0)
                .min(Comparator.comparing(RFQQuotation::getGrandTotal))
                .orElse(quotations.get(0));

        // Create PO using native query for PostgreSQL enum type
        // PENDING in Java maps to "DRAFT" in DB generic_status_t
        Integer requestedBy = rfq.getUserId() != null ? rfq.getUserId().intValue() : null;
        Integer supplierId = bestQuotation.getSupplierId();
        LocalDate orderDate = LocalDate.now();
        Integer totalAmount = bestQuotation.getGrandTotal() != null 
                ? bestQuotation.getGrandTotal().intValue() : null;
        
        // Calculate expected delivery date from quotation lead time
        LocalDate expectedDate = bestQuotation.getDeliveryLeadTimeDays() != null
                ? orderDate.plusDays(bestQuotation.getDeliveryLeadTimeDays())
                : orderDate.plusDays(7); // Default 7 days
        
        purchaseOrderRepository.insertPO(
                null,           // poNumber - auto-generated or null
                orderDate,
                expectedDate,
                supplierId,
                requestedBy,
                "DRAFT",        // status - PENDING maps to DRAFT in DB
                totalAmount,
                rfqId
        );
        
        // Get the newly created PO
        Long newPoId = purchaseOrderRepository.getLastInsertedId();
        PurchaseOrder savedPO = purchaseOrderRepository.findById(newPoId)
                .orElseThrow(() -> new RuntimeException("Failed to retrieve newly created PO"));

        // Create PO items from quotation items
        List<RFQQuotationItem> quotationItems = bestQuotation.getItems();
        if (quotationItems != null && !quotationItems.isEmpty()) {
            for (RFQQuotationItem quotationItem : quotationItems) {
                Integer unitPriceInt = quotationItem.getUnitPrice() != null 
                        ? quotationItem.getUnitPrice().intValue() : 0;
                
                purchaseOrderItemRepository.insertItem(
                        newPoId,
                        quotationItem.getProductId(),
                        unitPriceInt,
                        quotationItem.getQuantity(),
                        BigDecimal.ZERO // discount
                );
                
                logger.debug("Created PO item: product={}, qty={}, price={}", 
                        quotationItem.getProductName(), quotationItem.getQuantity(), unitPriceInt);
            }
            logger.info("Created {} PO items for PO {}", quotationItems.size(), newPoId);
        } else {
            // Fallback: if quotation has no items, use RFQ items
            logger.warn("No quotation items found, creating PO items from RFQ items");
            for (RFQItem rfqItem : items) {
                purchaseOrderItemRepository.insertItem(
                        newPoId,
                        rfqItem.getProductId(),
                        0, // unit price unknown
                        rfqItem.getQty(),
                        BigDecimal.ZERO
                );
            }
        }

        // Business Rule: Status changes to CONVERTED after PO creation
        // Use native query for PostgreSQL enum type (CONVERTED → "CLOSED" in DB)
        rfqRepository.updateStatusById(rfqId, "CLOSED");

        logger.info("Successfully converted RFQ {} to PO {} using quotation from {} with {} items", 
                rfqId, savedPO.getPoId(), bestQuotation.getSupplierName(), 
                quotationItems != null ? quotationItems.size() : items.size());

        PODTO dto = new PODTO();
        dto.setPoId(savedPO.getPoId());
        dto.setRfqId(rfqId);
        dto.setOrderDate(savedPO.getOrderDate());
        if (savedPO.getSupplierId() != null) {
            dto.setSupplierId(savedPO.getSupplierId().longValue());
        }
        dto.setSupplierName(bestQuotation.getSupplierName());
        return dto;
    }

    private RFQDTO mapToDTO(RFQ rfq) {
        RFQDTO dto = new RFQDTO();
        dto.setRfqId(rfq.getRfqId());
        dto.setUserId(rfq.getUserId());
        dto.setCreatedDate(rfq.getCreatedDate());
        dto.setStatus(rfq.getStatus().name());
        dto.setStatusArabic(STATUS_ARABIC.getOrDefault(rfq.getStatus().name(), "غير محدد"));

        // Load items with product details
        List<RFQItem> items = rfqItemRepository.findByRfq_RfqId(rfq.getRfqId());
        dto.setItems(items.stream()
                .map(this::mapItemToDTO)
                .collect(Collectors.toList()));
        dto.setItemsCount(items.size());

        // Load supplier responses (quotations)
        List<RFQQuotation> quotations = rfqQuotationRepository.findByRfq_RfqId(rfq.getRfqId());
        dto.setResponsesReceived(quotations.size());
        dto.setSuppliersInvited(5); // Default value; could be tracked in rfq_supplier table
        
        // Determine if can convert to PO
        boolean hasValidResponse = !quotations.isEmpty();
        boolean hasItems = !items.isEmpty();
        boolean notConverted = rfq.getStatus() != RFQStatus.CONVERTED;
        
        dto.setCanConvertToPO(hasValidResponse && hasItems && notConverted);
        
        if (!hasItems) {
            dto.setConversionBlockReason("يجب إضافة صنف واحد على الأقل");
        } else if (!hasValidResponse) {
            dto.setConversionBlockReason("لا يمكن التحويل قبل استلام رد مورد - ارفع عرض سعر PDF أولاً");
        } else if (!notConverted) {
            dto.setConversionBlockReason("تم تحويل هذا الطلب مسبقاً");
        }
        
        // Get best quotation info and map all supplier responses
        if (!quotations.isEmpty()) {
            Optional<RFQQuotation> bestQuote = quotations.stream()
                    .filter(q -> q.getGrandTotal() != null && q.getGrandTotal().compareTo(BigDecimal.ZERO) > 0)
                    .min(Comparator.comparing(RFQQuotation::getGrandTotal));
            
            if (bestQuote.isPresent()) {
                RFQQuotation best = bestQuote.get();
                dto.setBestQuoteTotal(best.getGrandTotal());
                dto.setBestQuoteSupplier(best.getSupplierName());
                dto.setBestQuoteLeadTimeDays(best.getDeliveryLeadTimeDays());
                
                // Set supplier info from best quote
                dto.setSupplierId(best.getSupplierId() != null ? best.getSupplierId().longValue() : null);
                dto.setSupplierName(best.getSupplierName());
            }
            
            // Map all supplier responses for details view
            dto.setSupplierResponses(quotations.stream()
                    .map(this::mapQuotationToDTO)
                    .collect(Collectors.toList()));
        }

        return dto;
    }
    
    private SupplierResponseDTO mapQuotationToDTO(RFQQuotation quotation) {
        SupplierResponseDTO dto = new SupplierResponseDTO();
        dto.setQuotationId(quotation.getQuotationId());
        dto.setRfqId(quotation.getRfq().getRfqId());
        dto.setSupplierId(quotation.getSupplierId());
        dto.setSupplierName(quotation.getSupplierName());
        
        // Determine status based on data present
        boolean hasTotal = quotation.getGrandTotal() != null && quotation.getGrandTotal().compareTo(BigDecimal.ZERO) > 0;
        boolean hasItems = quotation.getItems() != null && !quotation.getItems().isEmpty();
        
        if (hasTotal && hasItems) {
            dto.setStatus("EXTRACTED_SUCCESS");
            dto.setStatusArabic("تم الاستخراج بنجاح");
        } else if (hasTotal) {
            dto.setStatus("EXTRACTED_SUCCESS");
            dto.setStatusArabic("تم الاستخراج");
        } else {
            dto.setStatus("UPLOADED");
            dto.setStatusArabic("تم الرفع");
        }
        
        dto.setRfqNumber(quotation.getRfqNumber());
        dto.setQuotationDate(quotation.getQuotationDate());
        dto.setCurrency(quotation.getCurrency());
        dto.setSubtotal(quotation.getSubtotal());
        dto.setTax(quotation.getTax());
        dto.setGrandTotal(quotation.getGrandTotal());
        dto.setDeliveryLeadTimeDays(quotation.getDeliveryLeadTimeDays());
        
        // Map items with product lookup
        if (quotation.getItems() != null) {
            dto.setItems(quotation.getItems().stream()
                    .map(this::mapQuotationItemToDTO)
                    .collect(Collectors.toList()));
        }
        
        return dto;
    }
    
    private SupplierResponseItemDTO mapQuotationItemToDTO(RFQQuotationItem item) {
        SupplierResponseItemDTO dto = new SupplierResponseItemDTO();
        dto.setQuotationItemId(item.getQuotationItemId());
        dto.setProductId(item.getProductId());
        dto.setProductName(item.getProductName());
        dto.setQuantity(item.getQuantity());
        dto.setUnitPrice(item.getUnitPrice());
        dto.setTotalPrice(item.getTotalPrice());
        dto.setAvailability("IN_STOCK"); // Default
        
        // Try to get SKU from product table if productId exists
        if (item.getProductId() != null) {
            productRepository.findById(item.getProductId()).ifPresent(product -> {
                dto.setProductSku(product.getSku());
                if (dto.getProductName() == null || dto.getProductName().isEmpty()) {
                    dto.setProductName(product.getName());
                }
            });
        }

        return dto;
    }

    private RFQItemDTO mapItemToDTO(RFQItem item) {
        RFQItemDTO dto = new RFQItemDTO();
        dto.setRfqItemId(item.getRfqItemId());
        dto.setRfqId(item.getRfq().getRfqId());
        dto.setQty(item.getQty());
        
        // Handle null productId safely and fetch product details
        if (item.getProductId() != null) {
            dto.setProductId(item.getProductId().longValue());
            
            // Fetch product details from database
            productRepository.findById(item.getProductId()).ifPresentOrElse(
                product -> {
                    dto.setProductName(product.getName());
                    dto.setProductSku(product.getSku());
                    // Category could be fetched from product.getCategories() if needed
                },
                () -> {
                    dto.setProductName("منتج غير معروف");
                    dto.setProductSku(null);
                }
            );
        } else {
            dto.setProductName("منتج غير معروف");
        }
        
        return dto;
    }
}
