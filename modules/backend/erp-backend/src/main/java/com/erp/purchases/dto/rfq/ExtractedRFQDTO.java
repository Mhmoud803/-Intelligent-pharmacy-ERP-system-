package com.erp.purchases.dto.rfq;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * DTO for extracted RFQ data from PDF using AI
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExtractedRFQDTO {
    private String supplierName;
    private String rfqNumber;
    private LocalDate quotationDate;
    private String currency;
    private List<ExtractedRFQItemDTO> items;
    private BigDecimal subtotal;
    private BigDecimal tax;
    private BigDecimal grandTotal;
    private Integer deliveryLeadTimeDays;
}

