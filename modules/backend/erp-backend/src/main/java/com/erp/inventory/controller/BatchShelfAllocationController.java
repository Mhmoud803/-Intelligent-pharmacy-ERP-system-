package com.erp.inventory.controller;

import com.erp.inventory.dto.BatchShelfAllocationDto;
import com.erp.inventory.dto.UpsertBatchShelfAllocationRequest;
import com.erp.inventory.service.BatchShelfAllocationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/inventory/batches/{batchId}/shelves")
@org.springframework.web.bind.annotation.CrossOrigin(origins = "*")
public class BatchShelfAllocationController {

    private final BatchShelfAllocationService allocationService;

    public BatchShelfAllocationController(BatchShelfAllocationService allocationService) {
        this.allocationService = allocationService;
    }

    @GetMapping
    public List<BatchShelfAllocationDto> getAllocations(@PathVariable UUID batchId) {
        return allocationService.getAllocationsByBatch(batchId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BatchShelfAllocationDto createAllocation(@PathVariable UUID batchId,
            @Valid @RequestBody UpsertBatchShelfAllocationRequest request) {
        return allocationService.create(batchId, request);
    }

    @GetMapping("/{allocationId}")
    public BatchShelfAllocationDto getAllocation(@PathVariable UUID batchId,
            @PathVariable Integer allocationId) {
        return allocationService.getAllocation(allocationId);
    }

    @PatchMapping("/{allocationId}")
    public BatchShelfAllocationDto updateAllocation(@PathVariable UUID batchId,
            @PathVariable Integer allocationId,
            @Valid @RequestBody UpsertBatchShelfAllocationRequest request) {
        return allocationService.update(batchId, allocationId, request);
    }

    @DeleteMapping("/{allocationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAllocation(@PathVariable UUID batchId,
            @PathVariable Integer allocationId) {
        allocationService.delete(batchId, allocationId);
    }
}
