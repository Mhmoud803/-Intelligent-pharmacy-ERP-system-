package com.erp.purchases.dto.rfq;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * DTO for supplier response line item
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SupplierResponseItemDTO {
    private Long quotationItemId;
    
    // Product info
    private UUID productId;
    private String productName;
    private String productSku;
    
    // Offered pricing
    private Integer quantity;
    private BigDecimal unitPrice;
    private BigDecimal totalPrice;
    
    // Availability
    private String availability; // IN_STOCK, BACKORDER, OUT_OF_STOCK, UNKNOWN
}

