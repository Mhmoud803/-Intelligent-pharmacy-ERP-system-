package com.erp.purchases.service.rfq;

import com.erp.inventory.repository.ProductRepository;
import com.erp.purchases.dto.rfq.*;
import com.erp.purchases.dto.supplier.SupplierRecommendationConstraintsDTO;
import com.erp.purchases.dto.supplier.SupplierRecommendationQuoteDTO;
import com.erp.purchases.dto.supplier.SupplierRecommendationRequestDTO;
import com.erp.purchases.dto.supplier.SupplierRecommendationResponseDTO;
import com.erp.purchases.entity.*;
import com.erp.purchases.exception.BusinessException;
import com.erp.purchases.exception.ResourceNotFoundException;
import com.erp.purchases.repository.RFQRepository;
import com.erp.purchases.repository.RFQItemRepository;
import com.erp.purchases.repository.RFQQuotationRepository;
import com.erp.purchases.repository.SupplierRepository;
import com.erp.purchases.repository.PurchaseOrderRepository;
import com.erp.purchases.repository.PurchaseOrderItemRepository;
import com.erp.purchases.service.supplier.SupplierAnalyticsService;
import com.erp.shared.entity.Supplier;
import com.erp.shared.enums.RFQStatus;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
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
    private final SupplierAnalyticsService supplierAnalyticsService;
    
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

        // Insert all suppliers automatically
        List<Supplier> allSuppliers = supplierRepository.findAll();
        for (Supplier supplier : allSuppliers) {
            if (supplier.getSupplierId() != null) {
                rfqRepository.insertInvitedSupplier(newRfqId, supplier.getSupplierId().longValue());
            }
        }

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
        if (rfqItemRepository.existsByRfq_RfqIdAndProductId(rfqId, request.getProductId())) {
            throw new BusinessException("Product with ID " + request.getProductId() +
                    " already exists in this RFQ");
        }

        RFQItem item = new RFQItem();
        item.setRfq(rfq);
        item.setProductId(request.getProductId());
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

        // Create PO items from quotation items
        List<RFQQuotationItem> quotationItems = bestQuotation.getItems();
        if (quotationItems == null || quotationItems.isEmpty()) {
            throw new IllegalStateException("لا يمكن تحويل العرض إلى أمر شراء: عرض السعر لا يحتوي على أصناف");
        }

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
                "PENDING_FINANCE_APPROVAL", // default status for financial separation of duties
                totalAmount,
                rfqId
        );
        
        // Get the newly created PO
        Long newPoId = purchaseOrderRepository.getLastInsertedId();
        PurchaseOrder savedPO = purchaseOrderRepository.findById(newPoId)
                .orElseThrow(() -> new RuntimeException("Failed to retrieve newly created PO"));

        for (RFQQuotationItem quotationItem : quotationItems) {
            Integer unitPriceInt = quotationItem.getUnitPrice() != null 
                    ? quotationItem.getUnitPrice().intValue() : 0;
            
            // Explicitly resolve productId. If quotationItem lacks it, try to match by name from RFQ items
            UUID productId = quotationItem.getProductId();
            if (productId == null) {
                for (RFQItem rfqItem : items) {
                    if (quotationItem.getProductName() != null && rfqItem.getProductId() != null) {
                        // In a real app we'd match by name or keep track, here we just try to find a matching RFQ item
                        // For now we will just use the first RFQ item if we only have 1, or try to match.
                        // But since we can't do complex string matching easily, we'll assign it if items size is 1.
                        if (items.size() == 1) {
                            productId = rfqItem.getProductId();
                        }
                    }
                }
            }
            
            purchaseOrderItemRepository.insertItem(
                    newPoId,
                    productId,
                    unitPriceInt,
                    quotationItem.getQuantity(),
                    BigDecimal.ZERO // discount
            );
            
            logger.debug("Created PO item: product={}, qty={}, price={}", 
                    quotationItem.getProductName(), quotationItem.getQuantity(), unitPriceInt);
        }
        logger.info("Created {} PO items for PO {}", quotationItems.size(), newPoId);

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

    @Transactional(readOnly = true)
    public SupplierRecommendationResponseDTO recommendSuppliersForRFQ(Long rfqId, RFQRecommendationRequestDTO options) {
        RFQ rfq = rfqRepository.findById(rfqId)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ not found with id: " + rfqId));

        List<RFQItem> rfqItems = rfqItemRepository.findByRfq_RfqId(rfq.getRfqId());
        if (rfqItems.isEmpty()) {
            throw new BusinessException("لا يمكن توليد توصية بدون أصناف RFQ");
        }

        Map<String, Double> demands = rfqItems.stream()
                .filter(item -> item.getProductId() != null && item.getQty() != null && item.getQty() > 0)
                .collect(Collectors.groupingBy(
                        item -> String.valueOf(item.getProductId()),
                        Collectors.summingDouble(item -> item.getQty().doubleValue())
                ));

        if (demands.isEmpty()) {
            throw new BusinessException("بيانات أصناف RFQ غير صالحة للتوصية");
        }

        List<RFQQuotation> quotations = rfqQuotationRepository.findByRfq_RfqId(rfqId);
        if (quotations.isEmpty()) {
            throw new BusinessException("لا توجد عروض موردين بعد. ارفع عروض الأسعار أولاً");
        }

        Map<String, String> productNameToId = new HashMap<>();
        for (RFQItem item : rfqItems) {
            if (item.getProductId() == null) {
                continue;
            }
            productRepository.findById(item.getProductId()).ifPresent(product -> {
                if (product.getName() != null && !product.getName().isBlank()) {
                    productNameToId.put(normalizeName(product.getName()), String.valueOf(item.getProductId()));
                }
            });
        }

        List<SupplierRecommendationQuoteDTO> quotes = new ArrayList<>();
        List<String> candidateSupplierIds = new ArrayList<>();
        Map<String, Double> supplierLeadTimes = new HashMap<>();
        
        for (RFQQuotation quotation : quotations) {
            if (quotation.getItems() == null || quotation.getItems().isEmpty()) {
                continue;
            }
            String supplierName = quotation.getSupplierName();
            if (supplierName == null || supplierName.isBlank()) {
                continue;
            }

            String supplierId = resolveSupplierId(quotation);
            String safeSupplierId = (supplierId == null || supplierId.isBlank()) ? supplierName.trim() : supplierId;
            candidateSupplierIds.add(safeSupplierId);

            Double quotedLeadTime = quotation.getDeliveryLeadTimeDays() != null 
                    ? quotation.getDeliveryLeadTimeDays().doubleValue() 
                    : 4.0;
            supplierLeadTimes.put(safeSupplierId, quotedLeadTime);

            for (RFQQuotationItem item : quotation.getItems()) {
                if (item.getUnitPrice() == null || item.getUnitPrice().compareTo(BigDecimal.ZERO) <= 0) {
                    continue;
                }

                String resolvedProductId = resolveProductId(item, demands, productNameToId);
                if (resolvedProductId == null || !demands.containsKey(resolvedProductId)) {
                    continue;
                }

                quotes.add(new SupplierRecommendationQuoteDTO(
                        safeSupplierId,
                        supplierName,
                        resolvedProductId,
                        item.getUnitPrice().doubleValue(),
                        quotedLeadTime
                ));
            }
        }

        if (!candidateSupplierIds.isEmpty()) {
            addFallbackQuotesForMissingCoverage(quotes, candidateSupplierIds, demands, supplierLeadTimes);
        }
        addSystemSupplierFallbackQuotes(quotes, demands, supplierLeadTimes);

        if (quotes.isEmpty()) {
            throw new BusinessException("لا توجد عروض موردين صالحة للتوصية بعد. تأكد من رفع عرض سعر يحتوي بنود وأسعار، أو أكّد البيانات يدوياً");
        }

        SupplierRecommendationRequestDTO request = new SupplierRecommendationRequestDTO();
        request.setDemands(demands);
        request.setQuotes(quotes);

        if (options != null) {
            request.setTopNSuppliersFromRanking(options.getTopNSuppliersFromRanking());
            request.setObjective(options.getObjective());
            request.setCostWeight(options.getCostWeight());
            request.setPerformanceWeight(options.getPerformanceWeight());

            SupplierRecommendationConstraintsDTO constraints = new SupplierRecommendationConstraintsDTO();
            boolean hasConstraints = false;

            if (options.getMinSuppliers() != null) {
                constraints.setMinSuppliers(options.getMinSuppliers());
                hasConstraints = true;
            }
            if (options.getMaxSuppliers() != null) {
                constraints.setMaxSuppliers(options.getMaxSuppliers());
                hasConstraints = true;
            }
            if (options.getMaxSuppliersPerProduct() != null) {
                constraints.setMaxSuppliersPerProduct(options.getMaxSuppliersPerProduct());
                hasConstraints = true;
            }
            if (options.getMinOrderQty() != null) {
                constraints.setMinOrderQty(options.getMinOrderQty());
                hasConstraints = true;
            }

            if (hasConstraints) {
                request.setConstraints(constraints);
            }
        }

        try {
            SupplierRecommendationResponseDTO aiResponse = supplierAnalyticsService.recommendSuppliers(request);
            // FastAPI already sets aiMode="ai"; defend against older/refreshed clients.
            if (aiResponse != null && (aiResponse.getAiMode() == null || aiResponse.getAiMode().isBlank())) {
                aiResponse.setAiMode("ai");
            }
            return aiResponse;
        } catch (RuntimeException ex) {
            String message = ex.getMessage() != null ? ex.getMessage() : "";
            if (message.contains("HTTP 422")) {
                logger.warn("AI recommendation returned 422 for RFQ {}: {}. Falling back to local heuristic recommendation.",
                        rfqId, message);
                return buildLocalFallbackRecommendation(request);
            }
            if (message.contains("Cannot reach AI recommendation service")) {
                logger.warn("AI recommendation service unreachable for RFQ {}: {}. Falling back to local heuristic recommendation.",
                        rfqId, message);
                return buildLocalFallbackRecommendation(request);
            }
            throw ex;
        }
    }

    /**
     * Load the (supplierId → ccScore) and (name → ccScore) maps from the AI analytics
     * endpoint. Never throws: if the AI is unreachable we just return empty maps, and
     * the caller falls back to a neutral default.
     *
     * Key 0 of the returned array = by supplierId, key 1 = by supplier name.
     */
    @SuppressWarnings("unchecked")
    private Map<String, Double>[] fetchCcScoreMaps() {
        Map<String, Double> byId = new HashMap<>();
        Map<String, Double> byName = new HashMap<>();
        try {
            com.erp.purchases.dto.supplier.SupplierAnalyticsResponseDTO analytics =
                    supplierAnalyticsService.getSupplierAnalytics();
            if (analytics != null && analytics.getSuppliers() != null) {
                for (com.erp.purchases.dto.supplier.SupplierRankingItemDTO item : analytics.getSuppliers()) {
                    if (item == null || item.getCcScore() == null) continue;
                    if (item.getSupplierId() != null) byId.put(item.getSupplierId(), item.getCcScore());
                    if (item.getName() != null)       byName.put(item.getName(), item.getCcScore());
                }
            }
        } catch (Exception ex) {
            logger.warn("Could not fetch analytics ccScores for fallback (will use neutral 0.5): {}", ex.getMessage());
        }
        return new Map[]{ byId, byName };
    }

    private SupplierRecommendationResponseDTO buildLocalFallbackRecommendation(SupplierRecommendationRequestDTO request) {
        Map<String, List<SupplierRecommendationQuoteDTO>> quotesByProduct = new LinkedHashMap<>();
        for (SupplierRecommendationQuoteDTO quote : request.getQuotes()) {
            if (quote.getProductId() == null || quote.getSupplierId() == null || quote.getUnitPrice() == null || quote.getUnitPrice() <= 0) {
                continue;
            }
            quotesByProduct.computeIfAbsent(quote.getProductId(), key -> new ArrayList<>()).add(quote);
        }

        // Enrich with real AI analytics ccScores when available; fall back to a neutral
        // 0.5 (meaning "no evidence") so that the UI never shows a misleading 0.0.
        Map<String, Double>[] ccMaps = fetchCcScoreMaps();
        Map<String, Double> ccById   = ccMaps[0];
        Map<String, Double> ccByName = ccMaps[1];
        final double NEUTRAL_CC = 0.5;

        List<com.erp.purchases.dto.supplier.SupplierRecommendationAllocationDTO> allocations = new ArrayList<>();
        Map<String, com.erp.purchases.dto.supplier.SupplierRecommendationSupplierDTO> suppliersMap = new LinkedHashMap<>();

        double totalCost = 0.0;
        double weightedPerfSum = 0.0;
        double totalQty = 0.0;

        for (Map.Entry<String, Double> demandEntry : request.getDemands().entrySet()) {
            String productId = demandEntry.getKey();
            Double qty = demandEntry.getValue();
            if (qty == null || qty <= 0) {
                continue;
            }

            List<SupplierRecommendationQuoteDTO> productQuotes = quotesByProduct.getOrDefault(productId, List.of());
            SupplierRecommendationQuoteDTO bestQuote = productQuotes.stream()
                    .min(Comparator.comparing(SupplierRecommendationQuoteDTO::getUnitPrice))
                    .orElse(null);

            if (bestQuote == null) {
                continue;
            }

            double cost = qty * bestQuote.getUnitPrice();
            totalCost += cost;

            double ccScore = ccById.getOrDefault(bestQuote.getSupplierId(),
                             ccByName.getOrDefault(bestQuote.getSupplierName(), NEUTRAL_CC));
            weightedPerfSum += ccScore * qty;
            totalQty += qty;

            com.erp.purchases.dto.supplier.SupplierRecommendationAllocationDTO allocation =
                    new com.erp.purchases.dto.supplier.SupplierRecommendationAllocationDTO();
            allocation.setProductId(productId);
            allocation.setSupplier(bestQuote.getSupplierName() != null ? bestQuote.getSupplierName() : bestQuote.getSupplierId());
            allocation.setQuantity(qty);
            allocation.setUnitPrice(bestQuote.getUnitPrice());
            allocation.setCost(cost);
            allocation.setPerformanceScore(ccScore);

            // Use the delivery lead time given by the supplier
            double deliveryTime = 4.0;
            if (bestQuote != null && bestQuote.getDeliveryLeadTime() != null) {
                deliveryTime = bestQuote.getDeliveryLeadTime();
            }
            allocation.setPredictedLeadTime(Math.ceil(deliveryTime));

            allocations.add(allocation);

            final double finalCc = ccScore;
            suppliersMap.computeIfAbsent(bestQuote.getSupplierId(), ignored -> {
                com.erp.purchases.dto.supplier.SupplierRecommendationSupplierDTO supplier =
                        new com.erp.purchases.dto.supplier.SupplierRecommendationSupplierDTO();
                supplier.setSupplierId(bestQuote.getSupplierId());
                supplier.setName(bestQuote.getSupplierName() != null ? bestQuote.getSupplierName() : bestQuote.getSupplierId());
                supplier.setCcScore(Math.round(finalCc * 10000.0) / 10000.0);
                // 1..5 star scale, matching how the AI derives rating from ccScore.
                supplier.setRating(Math.round((1.0 + 4.0 * finalCc) * 100.0) / 100.0);
                return supplier;
            });
        }

        if (allocations.isEmpty()) {
            throw new BusinessException("لا يمكن توليد توصية لهذه البيانات. تحقق من اكتمال عروض الأسعار والقيود المختارة");
        }

        double avgPerf = (totalQty > 0.0) ? (weightedPerfSum / totalQty) : 0.0;

        com.erp.purchases.dto.supplier.SupplierRecommendationSummaryDTO summary =
                new com.erp.purchases.dto.supplier.SupplierRecommendationSummaryDTO();
        summary.setTotalCost(totalCost);
        summary.setAvgPerformanceScore(Math.round(avgPerf * 10000.0) / 10000.0);
        summary.setUsedSuppliersCount(new LinkedHashSet<>(suppliersMap.keySet()).size());

        SupplierRecommendationResponseDTO response = new SupplierRecommendationResponseDTO();
        response.setStatus("success");
        response.setAiMode("fallback-heuristic");
        response.setGeneratedAt(LocalDateTime.now().toString());
        response.setObjective(request.getObjective() != null ? request.getObjective() : "cost");
        response.setConstraints(request.getConstraints());
        response.setSummary(summary);
        response.setRecommendedSuppliers(new ArrayList<>(suppliersMap.values()));
        response.setAllocations(allocations);
        return response;
    }

    private String resolveSupplierId(RFQQuotation quotation) {
        if (quotation.getSupplierId() != null) {
            return String.valueOf(quotation.getSupplierId());
        }

        if (quotation.getSupplierName() == null || quotation.getSupplierName().isBlank()) {
            return null;
        }

        Optional<Supplier> byName = supplierRepository.findBySupplierNameIgnoreCase(quotation.getSupplierName().trim());
        return byName.map(supplier -> String.valueOf(supplier.getSupplierId())).orElse(null);
    }

    private String resolveProductId(RFQQuotationItem item,
                                    Map<String, Double> demands,
                                    Map<String, String> productNameToId) {
        if (item.getProductId() != null) {
            String productId = String.valueOf(item.getProductId());
            if (demands.containsKey(productId)) {
                return productId;
            }
        }

        if (item.getProductName() == null || item.getProductName().isBlank()) {
            return null;
        }

        return productNameToId.get(normalizeName(item.getProductName()));
    }

    private String normalizeName(String value) {
        return value == null ? "" : value.trim().replaceAll("\\s+", " ").toLowerCase();
    }

    private void addFallbackQuotesForMissingCoverage(List<SupplierRecommendationQuoteDTO> quotes,
                                                     List<String> supplierIds,
                                                     Map<String, Double> demands,
                                                     Map<String, Double> supplierLeadTimes) {
        Map<String, String> supplierDisplayName = new HashMap<>();
        for (SupplierRecommendationQuoteDTO quote : quotes) {
            if (quote.getSupplierId() != null && quote.getSupplierName() != null && !quote.getSupplierName().isBlank()) {
                supplierDisplayName.putIfAbsent(quote.getSupplierId(), quote.getSupplierName());
            }
        }

        Map<String, Boolean> existing = new HashMap<>();
        for (SupplierRecommendationQuoteDTO quote : quotes) {
            if (quote.getSupplierId() != null && quote.getProductId() != null) {
                existing.put(quote.getSupplierId() + "::" + quote.getProductId(), Boolean.TRUE);
            }
        }

        int added = 0;
        for (String supplierId : supplierIds.stream().distinct().toList()) {
            for (String productId : demands.keySet()) {
                String key = supplierId + "::" + productId;
                if (existing.containsKey(key)) {
                    continue;
                }

                BigDecimal fallbackPrice = resolveFallbackUnitPrice(productId);
                if (fallbackPrice.compareTo(BigDecimal.ZERO) <= 0) {
                    continue;
                }

                Double leadTime = supplierLeadTimes.getOrDefault(supplierId, 4.0);
                quotes.add(new SupplierRecommendationQuoteDTO(
                        supplierId,
                        supplierDisplayName.getOrDefault(supplierId, supplierId),
                        productId,
                        fallbackPrice.doubleValue(),
                        leadTime
                ));
                existing.put(key, Boolean.TRUE);
                added++;
            }
        }

        if (added > 0) {
            logger.warn("Added {} fallback quote rows to ensure recommendation coverage for all demanded products", added);
        }
    }

    private BigDecimal resolveFallbackUnitPrice(String productId) {
        try {
            java.util.UUID productPk = java.util.UUID.fromString(productId);
            return productRepository.findById(productPk)
                    .map(product -> {
                        BigDecimal cost = toBigDecimal(product.getCost());
                        if (cost.compareTo(BigDecimal.ZERO) > 0) {
                            return cost;
                        }
                        BigDecimal sellingPrice = toBigDecimal(product.getSellingPrice());
                        if (sellingPrice.compareTo(BigDecimal.ZERO) > 0) {
                            return sellingPrice;
                        }
                        return BigDecimal.ONE;
                    })
                    .orElse(BigDecimal.ONE);
        } catch (Exception ignored) {
            return BigDecimal.ONE;
        }
    }

    private void addSystemSupplierFallbackQuotes(List<SupplierRecommendationQuoteDTO> quotes,
                                                 Map<String, Double> demands,
                                                 Map<String, Double> supplierLeadTimes) {
        Map<String, Boolean> existing = new HashMap<>();
        for (SupplierRecommendationQuoteDTO quote : quotes) {
            if (quote.getSupplierId() != null && quote.getProductId() != null) {
                existing.put(quote.getSupplierId() + "::" + quote.getProductId(), Boolean.TRUE);
            }
        }

        int added = 0;
        List<Supplier> suppliers = supplierRepository.findAll();
        for (Supplier supplier : suppliers) {
            if (supplier.getSupplierId() == null || supplier.getSupplierName() == null || supplier.getSupplierName().isBlank()) {
                continue;
            }

            String supplierId = String.valueOf(supplier.getSupplierId());
            String supplierName = supplier.getSupplierName().trim();

            for (String productId : demands.keySet()) {
                String key = supplierId + "::" + productId;
                if (existing.containsKey(key)) {
                    continue;
                }

                BigDecimal fallbackPrice = resolveFallbackUnitPrice(productId);
                if (fallbackPrice.compareTo(BigDecimal.ZERO) <= 0) {
                    continue;
                }

                Double leadTime = supplierLeadTimes.getOrDefault(supplierId, 4.0);
                quotes.add(new SupplierRecommendationQuoteDTO(
                        supplierId,
                        supplierName,
                        productId,
                        fallbackPrice.doubleValue(),
                        leadTime
                ));
                existing.put(key, Boolean.TRUE);
                added++;
            }
        }

        if (added > 0) {
            logger.warn("Added {} system-supplier fallback quote rows for recommendation robustness", added);
        }
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        if (value instanceof Number number) {
            return BigDecimal.valueOf(number.doubleValue());
        }
        try {
            return new BigDecimal(value.toString());
        } catch (Exception ex) {
            return BigDecimal.ZERO;
        }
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
        dto.setSuppliersInvited((int) supplierRepository.count());
        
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
            dto.setProductId(item.getProductId());
            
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
