package com.erp.financial.dto;

import java.math.BigDecimal;
import java.util.List;

public record PeriodKpiDto(
        String period,
        BigDecimal totalSales,
        BigDecimal totalCogs,
        BigDecimal totalPurchases,
        BigDecimal netIncome,
        List<SaleInvoiceSummaryDto> invoices
) {}
