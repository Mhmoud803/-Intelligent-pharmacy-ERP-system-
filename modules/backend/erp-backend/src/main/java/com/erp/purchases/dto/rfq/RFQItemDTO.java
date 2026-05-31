package com.erp.purchases.dto.rfq;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RFQItemDTO {
    private Long rfqItemId;
    private Long rfqId;
    private UUID productId;
    private String productName;
    private String productSku;
    private String productCategory;
    private Integer qty;
    private BigDecimal unitPrice;
}
