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
}
