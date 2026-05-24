package com.erp.financial.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CreateBankAccountRequest(
        @NotBlank String bankName,
        @NotBlank String accountName,
        @NotBlank String accountNumber,
        String iban,
        String currencyCode,
        @NotNull BigDecimal openingBalance
) {
}
