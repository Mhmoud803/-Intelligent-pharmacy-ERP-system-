package com.erp.inventory.dto.anomaly;

import com.fasterxml.jackson.annotation.JsonProperty;

public record AnomalyProductDetailResponseDTO(
        @JsonProperty("product_code")
        String productCode,
        @JsonProperty("item_name")
        String itemName,
        @JsonProperty("total_weeks")
        Integer totalWeeks,
        @JsonProperty("active_weeks")
        Integer activeWeeks,
        @JsonProperty("activity_rate")
        Double activityRate,
        @JsonProperty("is_intermittent")
        Boolean isIntermittent,
        @JsonProperty("avg_weekly_qty")
        Double avgWeeklyQty,
        @JsonProperty("max_weekly_qty")
        Double maxWeeklyQty,
        @JsonProperty("total_qty_sold")
        Double totalQtySold,
        @JsonProperty("first_sale_week")
        String firstSaleWeek,
        @JsonProperty("last_sale_week")
        String lastSaleWeek,
        @JsonProperty("movement_category")
        String movementCategory,
        @JsonProperty("seasonality_label")
        String seasonalityLabel,
        @JsonProperty("backorder_risk_flag")
        Integer backorderRiskFlag,
        @JsonProperty("backorder_risk_proba")
        Double backorderRiskProba
) {}
