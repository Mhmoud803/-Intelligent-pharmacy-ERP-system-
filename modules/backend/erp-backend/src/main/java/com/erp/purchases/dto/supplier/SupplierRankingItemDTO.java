package com.erp.purchases.dto.supplier;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Represents a single supplier in the AI-ranked list.
 */
@Data
@NoArgsConstructor
public class SupplierRankingItemDTO {

    private Integer rank;

    @JsonProperty("supplierId")
    private String supplierId;

    private String name;

    @JsonProperty("ccScore")
    private Double ccScore;

    /** 1–5 star rating derived from CC score */
    private Double rating;

    /** "up" | "down" | "stable" */
    private String trend;

    @JsonProperty("totalOrders")
    private Integer totalOrders;

    @JsonProperty("totalValue")
    private Double totalValue;

    private SupplierKpisDTO kpis;

    @JsonProperty("performanceScores")
    private SupplierPerformanceScoresDTO performanceScores;

    @JsonProperty("radarData")
    private List<RadarDataPointDTO> radarData;
}
