package com.erp.purchases.dto.supplier;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SupplierRecommendationResponseDTO {
    private String status;
    private String generatedAt;
    private String objective;
    private SupplierRecommendationConstraintsDTO constraints;
    private SupplierRecommendationSummaryDTO summary;
    private List<SupplierRecommendationSupplierDTO> recommendedSuppliers;
    private List<SupplierRecommendationAllocationDTO> allocations;
}
