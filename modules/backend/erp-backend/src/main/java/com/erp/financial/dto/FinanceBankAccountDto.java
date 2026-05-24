package com.erp.financial.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record FinanceBankAccountDto(
        Long id,
        String bankName,
        String accountName,
        String accountNumber,
        String iban,
        String currencyCode,
        BigDecimal currentBalance,
        BigDecimal availableBalance,
        String status,
        LocalDateTime lastReconciledAt
) {
}
