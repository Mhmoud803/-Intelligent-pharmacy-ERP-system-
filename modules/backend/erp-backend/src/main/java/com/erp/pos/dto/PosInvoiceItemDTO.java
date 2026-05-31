package com.erp.pos.dto;

import java.math.BigDecimal;

import java.util.UUID;

public record PosInvoiceItemDTO(
        Long saleItemId,
        UUID productId,
        String productName,
        Integer quantitySold,
        BigDecimal unitPrice,
        BigDecimal discount,
        BigDecimal lineTotal
) {}
