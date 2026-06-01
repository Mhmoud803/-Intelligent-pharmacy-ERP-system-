package com.erp.purchases.service.rfq;

import com.erp.purchases.dto.rfq.ExtractedRFQDTO;
import com.erp.purchases.dto.rfq.ExtractedRFQItemDTO;
import com.erp.purchases.entity.RFQ;
import com.erp.purchases.entity.RFQItem;
import com.erp.purchases.entity.RFQQuotation;
import com.erp.purchases.entity.RFQQuotationItem;
import com.erp.purchases.exception.ResourceNotFoundException;
import com.erp.purchases.repository.RFQRepository;
import com.erp.purchases.repository.RFQQuotationRepository;
import com.erp.purchases.repository.SupplierRepository;
import com.erp.purchases.service.ai.LLaMAService;
import com.erp.purchases.service.pdf.PDFExtractionService;
import com.erp.shared.entity.Supplier;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service for handling RFQ PDF upload and AI extraction
 */
@Service
@RequiredArgsConstructor
public class RFQPDFService {

    private static final Logger logger = LoggerFactory.getLogger(RFQPDFService.class);
    
    // Track processing status to prevent duplicate submissions
    private final Map<String, Instant> processingStatus = new ConcurrentHashMap<>();
    private static final Duration PROCESSING_STALE_TIMEOUT = Duration.ofMinutes(2);

    private final RFQRepository rfqRepository;
    private final RFQQuotationRepository quotationRepository;
    private final SupplierRepository supplierRepository;
    private final PDFExtractionService pdfExtractionService;
    private final LLaMAService llamaService;
    
    /**
     * Extracts RFQ data from uploaded PDF with idempotency protection
     *
     * @param rfqId RFQ ID
     * @param file  PDF file
     * @return Extracted RFQ data
     */
    @Transactional(readOnly = true)
    public ExtractedRFQDTO extractFromPDF(Long rfqId, MultipartFile file) {
        Objects.requireNonNull(rfqId, "rfqId must not be null");

        // Generate idempotency key based on RFQ ID and file hash
        String idempotencyKey = generateIdempotencyKey(rfqId, file);
        
        // Check if already processing, but allow recovery from stale locks
        Instant existing = processingStatus.putIfAbsent(idempotencyKey, Instant.now());
        if (existing != null) {
            Duration runningFor = Duration.between(existing, Instant.now());
            if (runningFor.compareTo(PROCESSING_STALE_TIMEOUT) < 0) {
                throw new IllegalStateException("هذا الملف قيد المعالجة بالفعل - This file is already being processed");
            }

            logger.warn("Detected stale PDF processing lock for key {} (age: {}s). Replacing stale lock.",
                    idempotencyKey, runningFor.getSeconds());
            processingStatus.put(idempotencyKey, Instant.now());
        }
        
        RFQ rfq = rfqRepository.findById(rfqId)
            .orElseThrow(() -> new ResourceNotFoundException("RFQ not found with id: " + rfqId));

        try {

            // Step 1: Extract text from PDF
            logger.info("Extracting text from PDF for RFQ {} (file: {}, size: {} bytes)", 
                    rfqId, file.getOriginalFilename(), file.getSize());
            String extractedText = pdfExtractionService.extractText(file);
            logger.info("Extracted {} characters from PDF", extractedText.length());

            // Step 2: Use LLaMA to extract structured data
            logger.info("Calling LLaMA to extract structured data for RFQ {}", rfqId);
            ExtractedRFQDTO extractedData = llamaService.extractRFQData(extractedText);

            // Add metadata
            extractedData.setExtractedAt(java.time.LocalDateTime.now());
            extractedData.setPdfFileName(file.getOriginalFilename());
            extractedData.setPdfFileSize(file.getSize());
            extractedData.setExtractionStatus("SUCCESS");
            
            // Add validation notes if any issues detected
            String validationNotes = validateAndAnnotate(extractedData);
            extractedData.setValidationNotes(validationNotes);
            
            // Store raw data for debugging (only in dev mode, could be controlled by config)
            // extractedData.setRawExtractedText(extractedText.substring(0, Math.min(1000, extractedText.length())));
            // extractedData.setRawAIResponse(llamaService.getLastRawResponse());
            
            logger.info("Successfully extracted RFQ data for RFQ {}: supplier={}, items={}", 
                    rfqId, extractedData.getSupplierName(), extractedData.getItems().size());
            return extractedData;
            
        } catch (ResourceNotFoundException e) {
            throw e;
        } catch (Exception e) {
            logger.error("Error extracting RFQ data from PDF for RFQ {}: {}", rfqId, e.getMessage());
            return buildFallbackExtraction(rfq, file, e.getMessage());
        } finally {
            processingStatus.remove(idempotencyKey);
        }
    }

    private ExtractedRFQDTO buildFallbackExtraction(RFQ rfq, MultipartFile file, String failureReason) {
        ExtractedRFQDTO fallback = new ExtractedRFQDTO();
        fallback.setSupplierName("Unknown Supplier");
        fallback.setQuotationDate(LocalDate.now());
        fallback.setCurrency(null);
        fallback.setSubtotal(BigDecimal.ZERO);
        fallback.setTax(BigDecimal.ZERO);
        fallback.setGrandTotal(BigDecimal.ZERO);
        fallback.setDeliveryLeadTimeDays(null);
        fallback.setExtractedAt(LocalDateTime.now());
        fallback.setPdfFileName(file.getOriginalFilename());
        fallback.setPdfFileSize(file.getSize());
        fallback.setExtractionStatus("PARTIAL_FALLBACK");

        List<ExtractedRFQItemDTO> items = rfq.getItems() == null
                ? List.of()
                : rfq.getItems().stream()
                .map(this::toFallbackItem)
                .toList();

        if (items.isEmpty()) {
            ExtractedRFQItemDTO unknownItem = new ExtractedRFQItemDTO();
            unknownItem.setProductName("Unknown Product");
            unknownItem.setQuantity(1);
            unknownItem.setUnitPrice(BigDecimal.ZERO);
            unknownItem.setTotalPrice(BigDecimal.ZERO);
            items = List.of(unknownItem);
        }

        fallback.setItems(items);
        fallback.setValidationNotes(
                "⚠️ تم إرجاع نتيجة احتياطية بسبب فشل الاستخراج بالذكاء الاصطناعي - " +
                "Fallback response returned because AI extraction failed: " + failureReason
        );

        logger.warn("Returning fallback extraction for RFQ {} due to AI/PDF extraction failure: {}",
                rfq.getRfqId(), failureReason);
        return fallback;
    }

    private ExtractedRFQItemDTO toFallbackItem(RFQItem rfqItem) {
        ExtractedRFQItemDTO fallbackItem = new ExtractedRFQItemDTO();
        String productName = "Unknown Product";
        if (rfqItem.getProductId() != null) {
            productName = "Product #" + rfqItem.getProductId();
        }

        Integer quantity = rfqItem.getQty() != null && rfqItem.getQty() > 0 ? rfqItem.getQty() : 1;

        fallbackItem.setProductName(productName);
        fallbackItem.setQuantity(quantity);
        fallbackItem.setUnitPrice(BigDecimal.ZERO);
        fallbackItem.setTotalPrice(BigDecimal.ZERO);
        return fallbackItem;
    }
    
    /**
     * Generates an idempotency key based on RFQ ID and file content hash
     */
    private String generateIdempotencyKey(Long rfqId, MultipartFile file) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] fileBytes = file.getBytes();
            byte[] hash = md.digest(fileBytes);
            String fileHash = Base64.getEncoder().encodeToString(hash);
            return rfqId + ":" + fileHash;
        } catch (Exception e) {
            // Fallback to just rfqId + filename + size
            return rfqId + ":" + file.getOriginalFilename() + ":" + file.getSize();
        }
    }
    
    /**
     * Clears the processing status for an RFQ (useful for retry)
     */
    public void clearProcessingStatus(Long rfqId) {
        processingStatus.entrySet().removeIf(entry -> entry.getKey().startsWith(rfqId + ":"));
        logger.info("Cleared processing status for RFQ {}", rfqId);
    }

    /**
     * Confirms and saves extracted RFQ quotation data
     *
     * @param rfqId         RFQ ID
     * @param extractedData Extracted and confirmed data
     * @return Saved quotation
     */
    @Transactional
    public RFQQuotation confirmAndSave(Long rfqId, ExtractedRFQDTO extractedData) {
        Objects.requireNonNull(rfqId, "rfqId must not be null");

        // Validate RFQ exists
        RFQ rfq = rfqRepository.findById(rfqId)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ not found with id: " + rfqId));

        // Try to match supplier name to existing supplier in database
        Integer matchedSupplierId = null;
        if (extractedData.getSupplierName() != null && !extractedData.getSupplierName().isEmpty()) {
            matchedSupplierId = findMatchingSupplier(extractedData.getSupplierName());
            if (matchedSupplierId != null) {
                logger.info("Matched supplier '{}' to ID {}", extractedData.getSupplierName(), matchedSupplierId);
            } else {
                logger.warn("Could not match supplier '{}' to any existing supplier", extractedData.getSupplierName());
            }
        }

        // Find existing quotation to override, or create new
        List<RFQQuotation> existingQuotations = quotationRepository.findByRfq_RfqId(rfqId);
        RFQQuotation quotation = null;

        for (RFQQuotation q : existingQuotations) {
            boolean matchById = matchedSupplierId != null && matchedSupplierId.equals(q.getSupplierId());
            boolean matchByName = q.getSupplierName() != null && q.getSupplierName().equalsIgnoreCase(extractedData.getSupplierName());
            
            if (matchById || matchByName) {
                quotation = q;
                quotation.getItems().clear(); // Clear old items to replace them
                logger.info("Overriding existing quotation {} for RFQ {}", quotation.getQuotationId(), rfqId);
                break;
            }
        }

        if (quotation == null) {
            quotation = new RFQQuotation();
            quotation.setRfq(rfq);
            logger.info("Creating new quotation for RFQ {}", rfqId);
        }

        // Update quotation entity fields
        quotation.setSupplierName(extractedData.getSupplierName());
        quotation.setRfqNumber(extractedData.getRfqNumber());
        quotation.setQuotationDate(extractedData.getQuotationDate());
        quotation.setCurrency(extractedData.getCurrency());
        quotation.setSubtotal(extractedData.getSubtotal());
        quotation.setTax(extractedData.getTax());
        quotation.setGrandTotal(extractedData.getGrandTotal());
        quotation.setDeliveryLeadTimeDays(extractedData.getDeliveryLeadTimeDays());
        
        if (matchedSupplierId != null) {
            quotation.setSupplierId(matchedSupplierId);
        }

        // Create quotation items
        for (var itemDTO : extractedData.getItems()) {
            RFQQuotationItem item = new RFQQuotationItem();
            item.setQuotation(quotation);
            item.setProductName(itemDTO.getProductName());
            item.setQuantity(itemDTO.getQuantity());
            item.setUnitPrice(itemDTO.getUnitPrice());
            item.setTotalPrice(itemDTO.getTotalPrice());
            quotation.getItems().add(item);
        }

        // Save quotation (cascade will save items)
        RFQQuotation saved = quotationRepository.save(quotation);

        // Update RFQ status to QUOTED using native query (required for PostgreSQL enum type)
        // QUOTED in Java maps to "APPROVED" in DB generic_status_t
        rfqRepository.updateStatusById(rfqId, "APPROVED");

        logger.info("Saved quotation {} for RFQ {}", saved.getQuotationId(), rfqId);
        return saved;
    }
    
    /**
     * Validates extracted data and returns annotation notes for user review
     */
    private String validateAndAnnotate(ExtractedRFQDTO data) {
        StringBuilder notes = new StringBuilder();
        
        // Check for potential issues
        if (data.getCurrency() == null || data.getCurrency().isEmpty()) {
            notes.append("⚠️ العملة غير محددة - Currency not detected. ");
        }
        
        if (data.getQuotationDate() == null) {
            notes.append("⚠️ تاريخ العرض غير محدد - Quotation date not detected. ");
        }
        
        if (data.getItems() != null) {
            for (int i = 0; i < data.getItems().size(); i++) {
                var item = data.getItems().get(i);
                if (item.getQuantity() == null || item.getQuantity() <= 0) {
                    notes.append(String.format("⚠️ الصنف %d: الكمية غير صالحة. ", i + 1));
                }
                if (item.getUnitPrice() == null || item.getUnitPrice().compareTo(BigDecimal.ZERO) <= 0) {
                    notes.append(String.format("⚠️ الصنف %d: السعر غير صالح. ", i + 1));
                }
            }
        }
        
        // Check totals consistency
        if (data.getItems() != null && data.getGrandTotal() != null) {
            BigDecimal calculatedTotal = data.getItems().stream()
                    .filter(item -> item.getTotalPrice() != null)
                    .map(item -> item.getTotalPrice())
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            
            if (data.getTax() != null) {
                calculatedTotal = calculatedTotal.add(data.getTax());
            }
            
            BigDecimal difference = data.getGrandTotal().subtract(calculatedTotal).abs();
            if (difference.compareTo(new BigDecimal("1")) > 0) {
                notes.append("⚠️ المجموع الكلي قد لا يتطابق مع مجموع الأصناف - Total may not match items sum. ");
            }
        }
        
        return notes.length() > 0 ? notes.toString().trim() : null;
    }
    
    /**
     * Tries to find a matching supplier in the database by name.
     * First tries exact match (case-insensitive), then partial match.
     * 
     * @param supplierName The supplier name from the PDF
     * @return The supplier ID if found, null otherwise
     */
    private Integer findMatchingSupplier(String supplierName) {
        if (supplierName == null || supplierName.trim().isEmpty()) {
            return null;
        }
        
        String searchName = supplierName.trim();
        
        // Try exact match first (case-insensitive)
        Optional<Supplier> exactMatch = supplierRepository.findBySupplierNameIgnoreCase(searchName);
        if (exactMatch.isPresent()) {
            return exactMatch.get().getSupplierId().intValue();
        }
        
        // Try partial match - find suppliers whose name contains the search term
        List<Supplier> partialMatches = supplierRepository.findBySupplierNameContainingIgnoreCase(searchName);
        if (!partialMatches.isEmpty()) {
            // Return the first match
            return partialMatches.get(0).getSupplierId().intValue();
        }
        
        // Try reverse partial match - search term contains supplier name
        // This helps when PDF has extra text like "Pharma Co. Ltd." but DB has "Pharma Co."
        List<Supplier> allSuppliers = supplierRepository.findAll();
        for (Supplier supplier : allSuppliers) {
            if (searchName.toLowerCase().contains(supplier.getSupplierName().toLowerCase())) {
                return supplier.getSupplierId().intValue();
            }
        }
        
        return null;
    }
}

