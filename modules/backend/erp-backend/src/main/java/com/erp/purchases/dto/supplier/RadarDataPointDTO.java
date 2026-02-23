package com.erp.purchases.dto.supplier;

import lombok.Data;
import lombok.NoArgsConstructor;

/** Single point on the supplier radar chart (metric name + score 0-100). */
@Data
@NoArgsConstructor
public class RadarDataPointDTO {
    private String metric;
    private Double score;
}
