package com.erp.pos.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record PosInvoiceDTO(
        Long saleId,
        String locationName,
        String paymentMethod,
        String status,
        BigDecimal totalAmount,
        BigDecimal discount,
        BigDecimal netAmount,
        LocalDateTime transactionTimestamp,
        List<PosInvoiceItemDTO> items
) {}
