package com.erp.inventory.service;

import com.erp.inventory.dto.BatchShelfAllocationDto;
import com.erp.inventory.dto.UpsertBatchShelfAllocationRequest;

import java.util.List;

import java.util.UUID;

public interface BatchShelfAllocationService {

    List<BatchShelfAllocationDto> getAllocationsByBatch(UUID batchId);

    BatchShelfAllocationDto create(UUID batchId, UpsertBatchShelfAllocationRequest request);

    BatchShelfAllocationDto getAllocation(Integer allocationId);

    BatchShelfAllocationDto update(UUID batchId, Integer allocationId, UpsertBatchShelfAllocationRequest request);

    void delete(UUID batchId, Integer allocationId);
}
