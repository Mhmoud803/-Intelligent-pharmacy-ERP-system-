package com.erp.purchases.dto.supplier;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Portfolio-level KPI summary across all analysed suppliers. */
@Data
@NoArgsConstructor
public class SupplierAnalyticsSummaryDTO {

    @JsonProperty("avgOnTimeRate")
    private Double avgOnTimeRate;

    @JsonProperty("avgQualityRate")
    private Double avgQualityRate;

    @JsonProperty("avgFillRate")
    private Double avgFillRate;

    @JsonProperty("avgRating")
    private Double avgRating;

    @JsonProperty("totalSuppliersAnalyzed")
    private Integer totalSuppliersAnalyzed;

    @JsonProperty("topSupplierName")
    private String topSupplierName;
}
