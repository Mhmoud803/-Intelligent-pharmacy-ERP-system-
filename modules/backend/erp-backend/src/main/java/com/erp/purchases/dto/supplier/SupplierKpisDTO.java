package com.erp.purchases.dto.supplier;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Raw KPI values for a supplier (rates as %, price as currency unit). */
@Data
@NoArgsConstructor
public class SupplierKpisDTO {

    @JsonProperty("onTimeRate")
    private Double onTimeRate;

    @JsonProperty("fillRate")
    private Double fillRate;

    @JsonProperty("qualityRate")
    private Double qualityRate;

    @JsonProperty("avgPrice")
    private Double avgPrice;

    @JsonProperty("onTimeTrend")
    private Double onTimeTrend;

    @JsonProperty("qualityTrend")
    private Double qualityTrend;
}
