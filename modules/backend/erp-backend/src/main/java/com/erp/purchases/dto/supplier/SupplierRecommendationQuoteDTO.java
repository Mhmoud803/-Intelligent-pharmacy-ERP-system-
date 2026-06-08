package com.erp.purchases.dto.supplier;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SupplierRecommendationQuoteDTO {
    private String supplierId;
    private String supplierName;
    private String productId;
    private Double unitPrice;
    private Double deliveryLeadTime;

    // Custom constructor for backward compatibility with 4-arg instantiations
    public SupplierRecommendationQuoteDTO(String supplierId, String supplierName, String productId, Double unitPrice) {
        this.supplierId = supplierId;
        this.supplierName = supplierName;
        this.productId = productId;
        this.unitPrice = unitPrice;
        this.deliveryLeadTime = 4.0; // default fallback lead time
    }
}
