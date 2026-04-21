package com.erp.inventory.dto.forecast;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ForecastProductItemDTO(
        @JsonProperty("product_code")
        String productCode,
        @JsonProperty("item_name")
        String itemName
) {
}
