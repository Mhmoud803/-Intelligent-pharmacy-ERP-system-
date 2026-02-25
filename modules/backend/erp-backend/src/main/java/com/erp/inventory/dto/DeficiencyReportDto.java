package com.erp.inventory.dto;

import java.time.Instant;
import java.util.List;

/**
 * Programmatic deficiency report: low-stock + near-expiry (POV-INV-023).
 */
public record DeficiencyReportDto(
        List<LowStockProductDto> lowStockProducts,
        List<NearExpiryBatchDto> nearExpiryBatches,
        Instant generatedAt
) {}
