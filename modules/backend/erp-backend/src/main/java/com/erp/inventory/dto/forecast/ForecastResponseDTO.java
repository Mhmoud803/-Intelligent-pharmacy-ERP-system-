package com.erp.inventory.dto.forecast;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record ForecastResponseDTO(
        @JsonProperty("product_code")
        String productCode,
        @JsonProperty("item_name")
        String itemName,
        @JsonProperty("weeks_forecast")
        List<WeekForecastDTO> weeksForecast,
        @JsonProperty("total_forecast")
        Double totalForecast,
        @JsonProperty("safety_stock")
        Double safetyStock,
        @JsonProperty("current_stock")
        Double currentStock,
        @JsonProperty("recommended_order")
        Double recommendedOrder,
        @JsonProperty("history_weeks")
        Integer historyWeeks,
        @JsonProperty("avg_weekly_demand")
        Double avgWeeklyDemand
) {
}
