package com.erp.financial.dto;

import java.math.BigDecimal;

public record FinancialDashboardDto(
        BigDecimal totalBankBalance,
        BigDecimal openPayables,
        long overduePayablesCount,
        BigDecimal openReceivables,
        long overdueReceivablesCount,
        BigDecimal monthSales,
        BigDecimal monthPurchases,
        BigDecimal monthNetFlow,
        long bankAccountsCount,
        long journalEntriesCount
) {
}
