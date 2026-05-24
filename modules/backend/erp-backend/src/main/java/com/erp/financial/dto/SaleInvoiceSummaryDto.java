package com.erp.financial.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record SaleInvoiceSummaryDto(
        Long id,
        String documentNumber,
        LocalDate date,
        String paymentMethod,
        int itemCount,
        BigDecimal totalAmount,
        BigDecimal netAmount,
        List<SaleInvoiceLineDto> lines
) {}
