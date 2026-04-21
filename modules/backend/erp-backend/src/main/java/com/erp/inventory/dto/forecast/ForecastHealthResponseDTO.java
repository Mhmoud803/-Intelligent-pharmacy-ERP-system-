package com.erp.inventory.dto.forecast;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ForecastHealthResponseDTO(
        String status,
        String model,
        @JsonProperty("data_rows")
        Integer dataRows,
        @JsonProperty("products")
        Integer products
) {
}
