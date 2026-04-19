package com.erp.purchases.dto.supplier;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SupplierRecommendationConstraintsDTO {
    private Integer minSuppliers;
    private Integer maxSuppliers;
    private Integer maxSuppliersPerProduct;
    private Double minOrderQty;
}
