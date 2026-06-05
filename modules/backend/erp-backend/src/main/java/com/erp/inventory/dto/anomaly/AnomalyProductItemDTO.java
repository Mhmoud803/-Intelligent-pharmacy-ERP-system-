package com.erp.inventory.dto.anomaly;

import com.fasterxml.jackson.annotation.JsonProperty;

public record AnomalyProductItemDTO(
        @JsonProperty("product_code")
        String productCode,
        @JsonProperty("item_name")
        String itemName,
        @JsonProperty("movement_category")
        String movementCategory,
        @JsonProperty("seasonality_label")
        String seasonalityLabel,
        @JsonProperty("backorder_risk_flag")
        Integer backorderRiskFlag,
        @JsonProperty("backorder_risk_proba")
        Double backorderRiskProba,
        @JsonProperty("stock_cover_weeks")
        Double stockCoverWeeks
) {}
