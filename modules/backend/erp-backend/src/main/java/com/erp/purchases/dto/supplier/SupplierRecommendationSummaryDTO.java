package com.erp.purchases.dto.supplier;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SupplierRecommendationSummaryDTO {
    private Double totalCost;
    private Double avgPerformanceScore;
    private Integer usedSuppliersCount;
}
