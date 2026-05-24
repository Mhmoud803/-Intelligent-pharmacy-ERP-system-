package com.erp.financial.dto;

import java.math.BigDecimal;

public record JournalEntryLineDto(
        String accountCode,
        String accountName,
        BigDecimal debitAmount,
        BigDecimal creditAmount,
        String lineDescription
) {
}
