package com.erp.purchases.controller.rfq;

import com.erp.purchases.dto.rfq.ExtractedRFQDTO;
import com.erp.purchases.entity.RFQQuotation;
import com.erp.purchases.service.rfq.RFQPDFService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * Controller for RFQ PDF upload and AI extraction
 */
@RestController
@RequestMapping("/api/rfq")
@RequiredArgsConstructor
public class RFQPDFController {

    private final RFQPDFService rfqPDFService;

    /**
     * Upload PDF and extract RFQ data using AI
     *
     * @param rfqId RFQ ID
     * @param file  PDF file
     * @return Extracted RFQ data
     */
    @PostMapping("/{rfqId}/upload-pdf")
    // @PreAuthorize("hasRole('SUPPLIER_MANAGER')") // Temporarily disabled
    public ResponseEntity<ExtractedRFQDTO> uploadPDF(
            @PathVariable Long rfqId,
            @RequestParam("file") MultipartFile file) {
        try {
            ExtractedRFQDTO extractedData = rfqPDFService.extractFromPDF(rfqId, file);
            return ResponseEntity.ok(extractedData);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * Confirm and save extracted RFQ quotation data
     *
     * @param rfqId         RFQ ID
     * @param extractedData Extracted and confirmed data
     * @return Saved quotation
     */
    @PostMapping("/{rfqId}/confirm-extraction")
    // @PreAuthorize("hasRole('SUPPLIER_MANAGER')") // Temporarily disabled
    public ResponseEntity<RFQQuotation> confirmExtraction(
            @PathVariable Long rfqId,
            @RequestBody ExtractedRFQDTO extractedData) {
        try {
            RFQQuotation quotation = rfqPDFService.confirmAndSave(rfqId, extractedData);
            return ResponseEntity.ok(quotation);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
}

