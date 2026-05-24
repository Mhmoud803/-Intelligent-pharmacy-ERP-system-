package com.erp.financial.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record FinanceInvoiceDto(
        Long id,
        String documentNumber,
        String counterpartyName,
        String sourceReference,
        LocalDate issueDate,
        LocalDate dueDate,
        String status,
        BigDecimal totalAmount,
        BigDecimal settledAmount,
        BigDecimal balanceDue,
        String priorityOrPayer
) {
}
