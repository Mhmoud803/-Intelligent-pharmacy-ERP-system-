package com.erp.inventory.dto.forecast;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ForecastProductDetailResponseDTO(
        @JsonProperty("product_code")
        String productCode,
        @JsonProperty("item_name")
        String itemName,
        @JsonProperty("total_weeks")
        Integer totalWeeks,
        @JsonProperty("avg_weekly_qty")
        Double avgWeeklyQty,
        @JsonProperty("max_weekly_qty")
        Double maxWeeklyQty,
        @JsonProperty("total_qty_sold")
        Double totalQtySold,
        @JsonProperty("first_sale_week")
        String firstSaleWeek,
        @JsonProperty("last_sale_week")
        String lastSaleWeek
) {
}
