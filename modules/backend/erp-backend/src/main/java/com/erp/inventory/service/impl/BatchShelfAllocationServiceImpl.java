package com.erp.inventory.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.erp.inventory.dto.BatchShelfAllocationDto;
import com.erp.inventory.dto.UpsertBatchShelfAllocationRequest;
import com.erp.inventory.entity.BatchShelfAllocation;
import com.erp.inventory.entity.Shelf;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.mapper.BatchShelfAllocationMapper;
import com.erp.inventory.repository.BatchRepository;
import com.erp.inventory.repository.BatchShelfAllocationRepository;
import com.erp.inventory.repository.ShelfRepository;
import com.erp.inventory.service.BatchShelfAllocationService;
import java.util.UUID;

@Service
@Transactional
public class BatchShelfAllocationServiceImpl implements BatchShelfAllocationService {

    private final BatchShelfAllocationRepository allocationRepository;
    private final BatchRepository batchRepository;
    private final ShelfRepository shelfRepository;
    private final BatchShelfAllocationMapper allocationMapper;

    public BatchShelfAllocationServiceImpl(BatchShelfAllocationRepository allocationRepository,
                                           BatchRepository batchRepository,
                                           ShelfRepository shelfRepository,
                                           BatchShelfAllocationMapper allocationMapper) {
        this.allocationRepository = allocationRepository;
        this.batchRepository = batchRepository;
        this.shelfRepository = shelfRepository;
        this.allocationMapper = allocationMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<BatchShelfAllocationDto> getAllocationsByBatch(UUID batchId) {
        return allocationRepository.findByBatchId(batchId).stream().map(allocationMapper::toDto).toList();
    }

    @Override
    public BatchShelfAllocationDto create(UUID batchId, UpsertBatchShelfAllocationRequest request) {
        var batch = batchRepository.findById(batchId)
                .orElseThrow(() -> new NotFoundException("Batch not found: " + batchId));
        Shelf shelf = shelfRepository.findById(request.shelfId())
                .orElseThrow(() -> new NotFoundException("Shelf not found: " + request.shelfId()));
        BatchShelfAllocation allocation = new BatchShelfAllocation();
        allocation.setBatch(batch);
        allocation.setShelf(shelf);
        allocation.setQuantity(request.quantity());
        allocation.setThreshold(request.threshold());
        return allocationMapper.toDto(allocationRepository.save(allocation));
    }

    @Override
    @Transactional(readOnly = true)
    public BatchShelfAllocationDto getAllocation(Integer allocationId) {
        return allocationMapper.toDto(findAllocation(allocationId));
    }

    @Override
    public BatchShelfAllocationDto update(UUID batchId, Integer allocationId, UpsertBatchShelfAllocationRequest request) {
        BatchShelfAllocation allocation = findAllocation(allocationId);
        if (!allocation.getBatch().getId().equals(batchId)) {
            throw new NotFoundException("Allocation does not belong to batch: " + batchId);
        }
        if (request.shelfId() != null && !request.shelfId().equals(allocation.getShelf().getId())) {
            Shelf shelf = shelfRepository.findById(request.shelfId())
                    .orElseThrow(() -> new NotFoundException("Shelf not found: " + request.shelfId()));
            allocation.setShelf(shelf);
        }
        if (request.quantity() != null) allocation.setQuantity(request.quantity());
        if (request.threshold() != null) allocation.setThreshold(request.threshold());
        return allocationMapper.toDto(allocation);
    }

    @Override
    public void delete(UUID batchId, Integer allocationId) {
        BatchShelfAllocation allocation = findAllocation(allocationId);
        if (!allocation.getBatch().getId().equals(batchId)) {
            throw new NotFoundException("Allocation does not belong to batch: " + batchId);
        }
        allocationRepository.delete(allocation);
    }

    private BatchShelfAllocation findAllocation(Integer allocationId) {
        return allocationRepository.findById(allocationId)
                .orElseThrow(() -> new NotFoundException("Batch shelf allocation not found: " + allocationId));
    }
}
