package com.erp.dto.rfq;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SupplierQuotationDTO {
    private Long quotationId;
    private Long rfqId;
    private Long supplierId;
    private String supplierName;
    private Float delayTime;
    private BigDecimal totalAmount;
}

