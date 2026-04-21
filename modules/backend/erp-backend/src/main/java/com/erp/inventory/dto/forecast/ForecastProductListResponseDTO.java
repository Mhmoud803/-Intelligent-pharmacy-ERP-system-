package com.erp.inventory.dto.forecast;

import java.util.List;

public record ForecastProductListResponseDTO(
        Integer total,
        List<ForecastProductItemDTO> products
) {
}
