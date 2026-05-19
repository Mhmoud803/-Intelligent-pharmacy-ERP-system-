package com.erp.purchases.dto.po;

import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

@Data
public class PurchaseOrderItemRequestDTO {
    private Integer productId;
    private Integer quantity;
    private Integer unitPrice;
    private BigDecimal discount;
    private List<Integer> odooTaxIds;
}
