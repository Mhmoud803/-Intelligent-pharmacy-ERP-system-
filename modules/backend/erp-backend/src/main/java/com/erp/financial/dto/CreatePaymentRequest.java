package com.erp.financial.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreatePaymentRequest(
        @NotNull @DecimalMin("0.01") BigDecimal amount,
        @NotNull Long bankAccountId,
        @NotNull LocalDate paymentDate,
        @NotBlank String paymentMethod,
        String referenceNumber,
        String notes
) {
}
