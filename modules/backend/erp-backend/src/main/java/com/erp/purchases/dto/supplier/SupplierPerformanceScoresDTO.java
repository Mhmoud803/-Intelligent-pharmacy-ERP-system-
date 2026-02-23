package com.erp.purchases.dto.supplier;

import lombok.Data;
import lombok.NoArgsConstructor;

/** Normalised 0-10 scores per criterion, used by the radar / bar charts. */
@Data
@NoArgsConstructor
public class SupplierPerformanceScoresDTO {
    private Double delivery;
    private Double fill;
    private Double quality;
    private Double price;
    private Double deliveryTrend;
    private Double qualityTrend;
}
