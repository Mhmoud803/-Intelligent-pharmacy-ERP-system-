package com.erp.financial.dto;

import java.util.List;

public record FinancialWorkspaceDto(
        FinancialDashboardDto dashboard,
        List<FinanceBankAccountDto> banks,
        List<FinanceInvoiceDto> payables,
        List<FinanceInvoiceDto> receivables,
        List<GlAccountDto> accounts,
        List<JournalEntryDto> journalEntries
) {
}
