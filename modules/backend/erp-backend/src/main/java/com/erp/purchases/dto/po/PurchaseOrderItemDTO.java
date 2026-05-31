package com.erp.purchases.dto.po;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * DTO for Purchase Order line item with product details
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.ALWAYS)
public class PurchaseOrderItemDTO {
    
    private Long lineId;
    private Long poId;
    
    // Product info
    private UUID productId;
    private String productName;
    private String productSku;
    
    // Pricing
    private Integer quantity;
    private BigDecimal unitPrice;
    private BigDecimal discount;
    private BigDecimal lineTotal; // quantity * unitPrice - discount
}
