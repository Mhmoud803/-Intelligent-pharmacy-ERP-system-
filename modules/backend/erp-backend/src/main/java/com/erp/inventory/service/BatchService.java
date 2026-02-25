package com.erp.inventory.service;

import com.erp.inventory.dto.BatchClearanceRequest;
import com.erp.inventory.dto.BatchDto;
import com.erp.inventory.dto.UpsertBatchRequest;
import com.erp.inventory.enums.StockType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;

public interface BatchService {

    Page<BatchDto> searchBatches(Integer productId, Integer locationId, StockType stockType,
                                 LocalDate expiryBefore, String batchNumber, Pageable pageable);

    List<BatchDto> getAvailableBatchesFefo(Integer productId, Integer locationId);

    void validateBatchAvailableForSale(Integer batchId);

    BatchDto create(UpsertBatchRequest request);

    BatchDto getBatch(Integer batchId);

    BatchDto update(Integer batchId, UpsertBatchRequest request);

    BatchDto clearBatch(Integer batchId, BatchClearanceRequest request);

    void delete(Integer batchId);
}
