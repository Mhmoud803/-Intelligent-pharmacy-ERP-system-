package com.erp.purchases.dto.rfq;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RFQRecommendationRequestDTO {
    private Integer topNSuppliersFromRanking;
    private String objective;
    private Double costWeight;
    private Double performanceWeight;
    private Integer minSuppliers;
    private Integer maxSuppliers;
    private Integer maxSuppliersPerProduct;
    private Double minOrderQty;
}
