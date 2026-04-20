package com.erp.inventory.dto.forecast;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record ForecastRequestDTO(
        @NotBlank
        @JsonProperty("product_code")
        String productCode,

        @Min(1)
        @Max(26)
        @JsonProperty("weeks_ahead")
        Integer weeksAhead,

        @DecimalMin(value = "0.0", inclusive = true)
        @JsonProperty("current_stock")
        Double currentStock,

        @DecimalMin(value = "0.0", inclusive = true)
        @JsonProperty("safety_stock_weeks")
        Double safetyStockWeeks
) {
}
