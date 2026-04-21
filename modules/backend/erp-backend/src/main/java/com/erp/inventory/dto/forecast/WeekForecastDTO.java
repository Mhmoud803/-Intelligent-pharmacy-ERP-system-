package com.erp.inventory.dto.forecast;

import com.fasterxml.jackson.annotation.JsonProperty;

public record WeekForecastDTO(
        Integer week,
        Double forecast,
        @JsonProperty("lower_80")
        Double lower80,
        @JsonProperty("upper_80")
        Double upper80,
        @JsonProperty("lower_95")
        Double lower95,
        @JsonProperty("upper_95")
        Double upper95
) {
}
