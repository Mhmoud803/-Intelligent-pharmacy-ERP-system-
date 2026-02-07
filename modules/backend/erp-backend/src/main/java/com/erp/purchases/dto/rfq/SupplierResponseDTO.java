package com.erp.purchases.dto.rfq;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * DTO for supplier response (quotation) details
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SupplierResponseDTO {
    private Long quotationId;
    private Long rfqId;
    
    // Supplier info
    private Integer supplierId;
    private String supplierName;
    
    // Response status
    private String status; // NOT_UPLOADED, UPLOADED, EXTRACTED_SUCCESS, EXTRACTED_FAILED
    private String statusArabic;
    
    // Quotation details
    private String rfqNumber;
    
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate quotationDate;
    
    private String currency;
    private BigDecimal subtotal;
    private BigDecimal tax;
    private BigDecimal grandTotal;
    private Integer deliveryLeadTimeDays;
    
    // PDF info (placeholders for now)
    private String pdfFileName;
    private String pdfPath;
    
    // Extracted items
    private List<SupplierResponseItemDTO> items = new ArrayList<>();
    
    // Timestamps
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private java.time.LocalDateTime uploadedAt;
    
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private java.time.LocalDateTime extractedAt;
    
    // Error info for failed extractions
    private String extractionError;
}

