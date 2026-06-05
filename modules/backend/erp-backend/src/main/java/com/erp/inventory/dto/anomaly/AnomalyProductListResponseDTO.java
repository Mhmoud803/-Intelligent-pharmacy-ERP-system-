package com.erp.inventory.dto.anomaly;

import java.util.List;

public record AnomalyProductListResponseDTO(
        Integer total,
        List<AnomalyProductItemDTO> products
) {}
