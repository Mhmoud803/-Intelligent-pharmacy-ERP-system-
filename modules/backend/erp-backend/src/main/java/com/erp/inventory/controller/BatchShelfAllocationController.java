package com.erp.inventory.controller;

import com.erp.inventory.dto.BatchShelfAllocationDto;
import com.erp.inventory.dto.UpsertBatchShelfAllocationRequest;
import com.erp.inventory.service.BatchShelfAllocationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/batches/{batchId}/shelves")
public class BatchShelfAllocationController {

    private final BatchShelfAllocationService allocationService;

    public BatchShelfAllocationController(BatchShelfAllocationService allocationService) {
        this.allocationService = allocationService;
    }

    @GetMapping
    public List<BatchShelfAllocationDto> getAllocations(@PathVariable Integer batchId) {
        return allocationService.getAllocationsByBatch(batchId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BatchShelfAllocationDto createAllocation(@PathVariable Integer batchId,
                                                     @Valid @RequestBody UpsertBatchShelfAllocationRequest request) {
        return allocationService.create(batchId, request);
    }

    @GetMapping("/{allocationId}")
    public BatchShelfAllocationDto getAllocation(@PathVariable Integer batchId,
                                                 @PathVariable Integer allocationId) {
        return allocationService.getAllocation(allocationId);
    }

    @PatchMapping("/{allocationId}")
    public BatchShelfAllocationDto updateAllocation(@PathVariable Integer batchId,
                                                    @PathVariable Integer allocationId,
                                                    @Valid @RequestBody UpsertBatchShelfAllocationRequest request) {
        return allocationService.update(batchId, allocationId, request);
    }

    @DeleteMapping("/{allocationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAllocation(@PathVariable Integer batchId,
                                 @PathVariable Integer allocationId) {
        allocationService.delete(batchId, allocationId);
    }
}
