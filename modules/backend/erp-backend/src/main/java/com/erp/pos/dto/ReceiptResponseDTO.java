package com.erp.pos.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ReceiptResponseDTO(
        Long receiptId,
        BigDecimal totalAmount,
        LocalDateTime timestamp
) {
}
