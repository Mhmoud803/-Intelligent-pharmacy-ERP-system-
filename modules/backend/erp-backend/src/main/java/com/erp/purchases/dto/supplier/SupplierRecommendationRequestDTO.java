package com.erp.purchases.dto.supplier;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SupplierRecommendationRequestDTO {
    private Map<String, Double> demands;
    private List<SupplierRecommendationQuoteDTO> quotes;
    private Integer topNSuppliersFromRanking;
    private String objective;
    private Double costWeight;
    private Double performanceWeight;
    private SupplierRecommendationConstraintsDTO constraints;
}
