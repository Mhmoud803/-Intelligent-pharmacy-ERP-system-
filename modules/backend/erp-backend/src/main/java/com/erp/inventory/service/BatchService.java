package com.erp.inventory.service;

import com.erp.inventory.dto.BatchClearanceRequest;
import com.erp.inventory.dto.BatchDto;
import com.erp.inventory.dto.UpsertBatchRequest;
import com.erp.inventory.enums.StockType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;

import java.util.UUID;

public interface BatchService {

    Page<BatchDto> searchBatches(UUID productId, UUID locationId, StockType stockType,
                                 LocalDate expiryBefore, String batchNumber, Pageable pageable);

    List<BatchDto> getAvailableBatchesFefo(UUID productId, UUID locationId);

    void validateBatchAvailableForSale(UUID batchId);

    BatchDto create(UpsertBatchRequest request);

    BatchDto getBatch(UUID batchId);

    BatchDto update(UUID batchId, UpsertBatchRequest request);

    BatchDto clearBatch(UUID batchId, BatchClearanceRequest request);

    void delete(UUID batchId);
}
