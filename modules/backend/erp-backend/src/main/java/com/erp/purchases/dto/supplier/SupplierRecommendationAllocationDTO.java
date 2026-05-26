package com.erp.purchases.dto.supplier;

import com.fasterxml.jackson.annotation.JsonAlias;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SupplierRecommendationAllocationDTO {
    @JsonAlias("ProductID")
    private String productId;

    @JsonAlias("Supplier")
    private String supplier;

    @JsonAlias("Quantity")
    private Double quantity;

    @JsonAlias("UnitPrice")
    private Double unitPrice;

    @JsonAlias("Cost")
    private Double cost;

    @JsonAlias("PerformanceScore")
    private Double performanceScore;

    @JsonAlias("predictedLeadTime")
    private Double predictedLeadTime;
}
