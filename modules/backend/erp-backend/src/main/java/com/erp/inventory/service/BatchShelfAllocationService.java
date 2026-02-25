package com.erp.inventory.service;

import com.erp.inventory.dto.BatchShelfAllocationDto;
import com.erp.inventory.dto.UpsertBatchShelfAllocationRequest;

import java.util.List;

public interface BatchShelfAllocationService {

    List<BatchShelfAllocationDto> getAllocationsByBatch(Integer batchId);

    BatchShelfAllocationDto create(Integer batchId, UpsertBatchShelfAllocationRequest request);

    BatchShelfAllocationDto getAllocation(Integer allocationId);

    BatchShelfAllocationDto update(Integer batchId, Integer allocationId, UpsertBatchShelfAllocationRequest request);

    void delete(Integer batchId, Integer allocationId);
}
