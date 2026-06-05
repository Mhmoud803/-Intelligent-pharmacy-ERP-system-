package com.erp.inventory.dto.anomaly;

import com.fasterxml.jackson.annotation.JsonProperty;

public record AnomalySummaryResponseDTO(
        @JsonProperty("total_products")
        Integer totalProducts,
        @JsonProperty("fast_moving")
        Integer fastMoving,
        @JsonProperty("medium_moving")
        Integer mediumMoving,
        @JsonProperty("slow_moving")
        Integer slowMoving,
        @JsonProperty("non_moving")
        Integer nonMoving,
        Integer seasonal,
        Integer regular,
        @JsonProperty("insufficient_data")
        Integer insufficientData,
        @JsonProperty("at_backorder_risk")
        Integer atBackorderRisk,
        @JsonProperty("backorder_risk_pct")
        Double backorderRiskPct
) {}
