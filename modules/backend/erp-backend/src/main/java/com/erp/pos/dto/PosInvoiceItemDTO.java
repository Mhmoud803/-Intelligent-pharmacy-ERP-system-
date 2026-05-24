package com.erp.pos.dto;

import java.math.BigDecimal;

public record PosInvoiceItemDTO(
        Long saleItemId,
        Integer productId,
        String productName,
        Integer quantitySold,
        BigDecimal unitPrice,
        BigDecimal discount,
        BigDecimal lineTotal
) {}
