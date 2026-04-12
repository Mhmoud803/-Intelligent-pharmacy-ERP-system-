package com.erp.purchases.dto.supplier;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Top-level response from the Python AI analytics service.
 * Mirrors the JSON structure returned by api.py /api/analytics/suppliers
 */
@Data
@NoArgsConstructor
public class SupplierAnalyticsResponseDTO {

    private String status;

    @JsonProperty("dataSource")
    private String dataSource;

    @JsonProperty("generatedAt")
    private String generatedAt;

    @JsonProperty("computedInSec")
    private Double computedInSec;

    private List<SupplierRankingItemDTO> suppliers;

    private SupplierAnalyticsSummaryDTO summary;
}
