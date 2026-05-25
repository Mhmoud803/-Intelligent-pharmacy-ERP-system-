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
        @com.fasterxml.jackson.databind.annotation.JsonDeserialize(using = CeilIntegerDeserializer.class)
        Integer recommendedOrder,
        @JsonProperty("history_weeks")
        Integer historyWeeks,
        @JsonProperty("avg_weekly_demand")
        Double avgWeeklyDemand
) {
    public static class CeilIntegerDeserializer extends com.fasterxml.jackson.databind.JsonDeserializer<Integer> {
        @Override
        public Integer deserialize(com.fasterxml.jackson.core.JsonParser p, com.fasterxml.jackson.databind.DeserializationContext ctxt) throws java.io.IOException {
            return (int) Math.ceil(p.getValueAsDouble());
        }
    }
}
