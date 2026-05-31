package com.erp.purchases.dto.po;

import lombok.Data;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Data
public class PurchaseOrderItemRequestDTO {
    private UUID productId;
    private Integer quantity;
    private Integer unitPrice;
    private BigDecimal discount;
    private List<Integer> odooTaxIds;
}
