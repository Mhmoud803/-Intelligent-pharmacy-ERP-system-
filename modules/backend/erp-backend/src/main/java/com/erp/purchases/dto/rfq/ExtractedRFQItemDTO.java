package com.erp.purchases.dto.rfq;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * DTO for extracted RFQ line item from PDF
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExtractedRFQItemDTO {
    private String productName;
    private Integer quantity;
    private BigDecimal unitPrice;
    private BigDecimal totalPrice;
}

