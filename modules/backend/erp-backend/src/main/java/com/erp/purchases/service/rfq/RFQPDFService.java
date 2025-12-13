package com.erp.purchases.service.rfq;

import com.erp.purchases.dto.rfq.ExtractedRFQDTO;
import com.erp.purchases.entity.RFQ;
import com.erp.purchases.entity.RFQItem;
import com.erp.purchases.entity.RFQQuotation;
import com.erp.purchases.entity.RFQQuotationItem;
import com.erp.purchases.exception.ResourceNotFoundException;
import com.erp.purchases.repository.RFQRepository;
import com.erp.purchases.repository.RFQQuotationRepository;
import com.erp.purchases.service.ai.LLaMAService;
import com.erp.purchases.service.pdf.PDFExtractionService;
import com.erp.shared.enums.RFQStatus;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;

/**
 * Service for handling RFQ PDF upload and AI extraction
 */
@Service
@RequiredArgsConstructor
public class RFQPDFService {

    private static final Logger logger = LoggerFactory.getLogger(RFQPDFService.class);

    private final RFQRepository rfqRepository;
    private final RFQQuotationRepository quotationRepository;
    private final PDFExtractionService pdfExtractionService;
    private final LLaMAService llamaService;

    /**
     * Extracts RFQ data from uploaded PDF
     *
     * @param rfqId RFQ ID
     * @param file  PDF file
     * @return Extracted RFQ data
     */
    @Transactional(readOnly = true)
    public ExtractedRFQDTO extractFromPDF(Long rfqId, MultipartFile file) {
        // Validate RFQ exists
        RFQ rfq = rfqRepository.findById(rfqId)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ not found with id: " + rfqId));

        try {
            // Step 1: Extract text from PDF
            logger.info("Extracting text from PDF for RFQ {}", rfqId);
            String extractedText = pdfExtractionService.extractText(file);

            // Step 2: Use LLaMA to extract structured data
            logger.info("Extracting structured data using LLaMA for RFQ {}", rfqId);
            ExtractedRFQDTO extractedData = llamaService.extractRFQData(extractedText);

            logger.info("Successfully extracted RFQ data for RFQ {}", rfqId);
            return extractedData;
        } catch (Exception e) {
            logger.error("Error extracting RFQ data from PDF", e);
            throw new RuntimeException("Failed to extract RFQ data from PDF: " + e.getMessage(), e);
        }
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
        // Validate RFQ exists
        RFQ rfq = rfqRepository.findById(rfqId)
                .orElseThrow(() -> new ResourceNotFoundException("RFQ not found with id: " + rfqId));

        // Create quotation entity
        RFQQuotation quotation = new RFQQuotation();
        quotation.setRfq(rfq);
        quotation.setSupplierName(extractedData.getSupplierName());
        quotation.setRfqNumber(extractedData.getRfqNumber());
        quotation.setQuotationDate(extractedData.getQuotationDate());
        quotation.setCurrency(extractedData.getCurrency());
        quotation.setSubtotal(extractedData.getSubtotal());
        quotation.setTax(extractedData.getTax());
        quotation.setGrandTotal(extractedData.getGrandTotal());
        quotation.setDeliveryLeadTimeDays(extractedData.getDeliveryLeadTimeDays());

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

        // Update RFQ status to QUOTED
        rfq.setStatus(RFQStatus.QUOTED);
        rfqRepository.save(rfq);

        logger.info("Saved quotation {} for RFQ {}", saved.getQuotationId(), rfqId);
        return saved;
    }
}

