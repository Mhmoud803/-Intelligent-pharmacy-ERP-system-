package com.erp.inventory.service;

import com.erp.inventory.dto.CreateReplenishmentRequest;
import com.erp.inventory.dto.LowStockProductDto;
import com.erp.inventory.dto.ReplenishmentRequestDto;

import java.util.List;

public interface LowStockService {

    List<LowStockProductDto> getLowStockProducts(String search, Integer categoryId, Integer locationId);

    ReplenishmentRequestDto createReplenishmentRequest(CreateReplenishmentRequest request);

    ReplenishmentRequestDto getReplenishmentRequest(Long id);

    boolean hasOpenRequest(Integer productId, Integer locationId);

    /**
     * Update replenishment request status with allowed transitions:
     * DRAFT/OPEN -> APPROVED -> SENT -> RECEIVED (and REJECTED/CLOSED/CANCELLED from draft/open).
     */
    ReplenishmentRequestDto updateReplenishmentStatus(Long id, String newStatus);
}
