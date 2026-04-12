package com.erp.purchases.dto.rfq;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RFQDTO {
    private Long rfqId;
    private Long userId;
    private String userName;
    
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate createdDate;
    
    private String status;
    private String statusArabic;
    
    // Legacy fields (kept for compatibility)
    private Long supplierId;
    private String supplierName;
    
    // Items with product details
    private List<RFQItemDTO> items = new ArrayList<>();
    private Integer itemsCount;
    
    // Supplier response tracking
    private Integer responsesReceived;
    private Integer suppliersInvited;
    private Boolean canConvertToPO;
    private String conversionBlockReason;
    
    // Best quotation info (from supplier responses)
    private BigDecimal bestQuoteTotal;
    private String bestQuoteSupplier;
    private Integer bestQuoteLeadTimeDays;
    
    // Supplier responses (quotations) - for details view
    private List<SupplierResponseDTO> supplierResponses = new ArrayList<>();
}
