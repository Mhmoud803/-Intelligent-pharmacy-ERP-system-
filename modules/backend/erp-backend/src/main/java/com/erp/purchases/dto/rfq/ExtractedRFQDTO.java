package com.erp.purchases.dto.rfq;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO for extracted RFQ data from PDF using AI
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ExtractedRFQDTO {
    // Core extracted fields
    private String supplierName;
    private String rfqNumber;
    
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate quotationDate;
    
    private String currency;
    private List<ExtractedRFQItemDTO> items;
    private BigDecimal subtotal;
    private BigDecimal tax;
    private BigDecimal grandTotal;
    private Integer deliveryLeadTimeDays;
    
    // Metadata for debugging and audit
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String rawExtractedText;
    
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String rawAIResponse;
    
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime extractedAt;
    
    private String extractionStatus; // SUCCESS, PARTIAL, NEEDS_REVIEW
    
    private String pdfFileName;
    private Long pdfFileSize;
    
    // Validation notes for user
    private String validationNotes;
}

