package com.erp.inventory.service;

import com.erp.inventory.dto.CreateReplenishmentRequest;
import com.erp.inventory.dto.LowStockProductDto;
import com.erp.inventory.dto.ReplenishmentRequestDto;

import java.util.List;

import java.util.UUID;

public interface LowStockService {

    List<LowStockProductDto> getLowStockProducts(String search, Integer categoryId, UUID locationId);

    ReplenishmentRequestDto createReplenishmentRequest(CreateReplenishmentRequest request);

    ReplenishmentRequestDto getReplenishmentRequest(Long id);

    boolean hasOpenRequest(UUID productId, UUID locationId);

    /**
     * Update replenishment request status with allowed transitions:
     * DRAFT/OPEN -> APPROVED -> SENT -> RECEIVED (and REJECTED/CLOSED/CANCELLED from draft/open).
     */
    ReplenishmentRequestDto updateReplenishmentStatus(Long id, String newStatus);
}
