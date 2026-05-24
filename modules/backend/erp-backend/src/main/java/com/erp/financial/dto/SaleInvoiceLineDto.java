package com.erp.financial.dto;

import java.math.BigDecimal;

public record SaleInvoiceLineDto(
        String productName,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal
) {}
