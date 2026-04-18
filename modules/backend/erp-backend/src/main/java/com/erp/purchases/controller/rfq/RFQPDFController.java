package com.erp.purchases.controller.rfq;

import com.erp.purchases.dto.rfq.ExtractedRFQDTO;
import com.erp.purchases.entity.RFQQuotation;
import com.erp.purchases.service.rfq.RFQPDFService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.Map;

/**
 * Controller for RFQ PDF upload and AI extraction
 */
@RestController
@RequestMapping("/api/rfq")
@RequiredArgsConstructor
public class RFQPDFController {

    private static final Logger logger = LoggerFactory.getLogger(RFQPDFController.class);
    private final RFQPDFService rfqPDFService;

    /**
     * Upload PDF and extract RFQ data using AI
     *
     * @param rfqId RFQ ID
     * @param file  PDF file
     * @return Extracted RFQ data or error response
     */
    @PostMapping("/{rfqId}/upload-pdf")
    public ResponseEntity<?> uploadPDF(
            @PathVariable Long rfqId,
            @RequestParam("file") MultipartFile file) {
        
        logger.info("Received PDF upload request for RFQ {}, file: {}, size: {} bytes", 
                rfqId, file.getOriginalFilename(), file.getSize());
        
        try {
            // Validate file
            if (file.isEmpty()) {
                return errorResponse(HttpStatus.BAD_REQUEST, "الملف فارغ - Please select a PDF file");
            }
            
            if (!isPdfFile(file)) {
                return errorResponse(HttpStatus.BAD_REQUEST, "نوع الملف غير صالح - Please upload a PDF file");
            }
            
            if (file.getSize() > 10 * 1024 * 1024) {
                return errorResponse(HttpStatus.BAD_REQUEST, "حجم الملف كبير جداً - File must be less than 10MB");
            }
            
            ExtractedRFQDTO extractedData = rfqPDFService.extractFromPDF(rfqId, file);
            logger.info("Successfully extracted data from PDF for RFQ {}", rfqId);
            return ResponseEntity.ok(extractedData);
            
        } catch (IllegalArgumentException e) {
            logger.warn("Validation error for RFQ {}: {}", rfqId, e.getMessage());
            return errorResponse(HttpStatus.BAD_REQUEST, e.getMessage());
        } catch (IllegalStateException e) {
            logger.warn("Concurrent processing conflict for RFQ {}: {}", rfqId, e.getMessage());
            return errorResponse(HttpStatus.CONFLICT, e.getMessage());
        } catch (Exception e) {
            logger.error("Error processing PDF for RFQ {}: {}", rfqId, e.getMessage(), e);
            String userMessage = extractUserFriendlyMessage(e);
            return errorResponse(HttpStatus.INTERNAL_SERVER_ERROR, userMessage);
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
    public ResponseEntity<?> confirmExtraction(
            @PathVariable Long rfqId,
            @RequestBody ExtractedRFQDTO extractedData) {
        
        logger.info("Confirming extraction for RFQ {}", rfqId);
        
        try {
            // Validate data
            if (extractedData == null) {
                return errorResponse(HttpStatus.BAD_REQUEST, "لا توجد بيانات للحفظ - No data to save");
            }
            if (extractedData.getSupplierName() == null || extractedData.getSupplierName().trim().isEmpty()) {
                return errorResponse(HttpStatus.BAD_REQUEST, "اسم المورد مطلوب - Supplier name is required");
            }
            if (extractedData.getItems() == null || extractedData.getItems().isEmpty()) {
                return errorResponse(HttpStatus.BAD_REQUEST, "يجب إضافة صنف واحد على الأقل - At least one item is required");
            }
            
            RFQQuotation quotation = rfqPDFService.confirmAndSave(rfqId, extractedData);
            logger.info("Successfully saved quotation {} for RFQ {}", quotation.getQuotationId(), rfqId);
            return ResponseEntity.ok(quotation);
            
        } catch (Exception e) {
            logger.error("Error saving quotation for RFQ {}: {}", rfqId, e.getMessage(), e);
            return errorResponse(HttpStatus.INTERNAL_SERVER_ERROR, 
                    "فشل في حفظ البيانات - Failed to save quotation: " + e.getMessage());
        }
    }
    
    /**
     * Check if file is a PDF
     */
    private boolean isPdfFile(MultipartFile file) {
        String contentType = file.getContentType();
        String filename = file.getOriginalFilename();
        
        boolean isPdfContentType = contentType != null && 
                (contentType.equals("application/pdf") || contentType.equals("application/x-pdf"));
        boolean hasPdfExtension = filename != null && filename.toLowerCase().endsWith(".pdf");
        
        return isPdfContentType || hasPdfExtension;
    }
    
    /**
     * Create standardized error response
     */
    private ResponseEntity<Map<String, String>> errorResponse(HttpStatus status, String message) {
        Map<String, String> error = new HashMap<>();
        error.put("error", message);
        error.put("status", status.name());
        return ResponseEntity.status(status).body(error);
    }
    
    /**
     * Extract user-friendly message from exception
     */
    private String extractUserFriendlyMessage(Exception e) {
        String message = e.getMessage();
        
        if (message == null) {
            return "خطأ غير متوقع - An unexpected error occurred";
        }
        
        if (message.contains("Connection refused") || message.contains("Cannot connect")) {
            return "خدمة الذكاء الاصطناعي غير متاحة - AI service unavailable. Please ensure Ollama is running.";
        }
        
        if (message.contains("timeout") || message.contains("Timeout")) {
            return "انتهت مهلة المعالجة - Processing timeout. Try with a shorter PDF.";
        }
        
        if (message.contains("empty") || message.contains("no extractable text")) {
            return "لا يمكن استخراج نص من الملف - PDF appears empty or is a scanned image. Try a text-based PDF.";
        }
        
        if (message.contains("parse") || message.contains("JSON")) {
            return "تعذر استخراج البيانات - Failed to extract structured data from PDF. Please try again.";
        }
        
        // Return original message if it contains Arabic (likely already user-friendly)
        if (message.matches(".*[\\u0600-\\u06FF].*")) {
            return message;
        }
        
        return "خطأ في المعالجة - " + message;
    }
}

