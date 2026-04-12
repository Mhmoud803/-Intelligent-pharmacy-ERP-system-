package com.erp.inventory.controller;

import com.erp.inventory.dto.BatchShelfAllocationDto;
import com.erp.inventory.dto.UpsertBatchShelfAllocationRequest;
import com.erp.inventory.service.BatchShelfAllocationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/batches/{batchId}/shelves")
@org.springframework.web.bind.annotation.CrossOrigin(origins = "*")
public class BatchShelfAllocationController {

    private final BatchShelfAllocationService allocationService;

    public BatchShelfAllocationController(BatchShelfAllocationService allocationService) {
        this.allocationService = allocationService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('INVENTORY_VIEW','INVENTORY_MANAGER')")
    public List<BatchShelfAllocationDto> getAllocations(@PathVariable Integer batchId) {
        return allocationService.getAllocationsByBatch(batchId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('INVENTORY_MANAGER')")
    public BatchShelfAllocationDto createAllocation(@PathVariable Integer batchId,
            @Valid @RequestBody UpsertBatchShelfAllocationRequest request) {
        return allocationService.create(batchId, request);
    }

    @GetMapping("/{allocationId}")
    @PreAuthorize("hasAnyRole('INVENTORY_VIEW','INVENTORY_MANAGER')")
    public BatchShelfAllocationDto getAllocation(@PathVariable Integer batchId,
            @PathVariable Integer allocationId) {
        return allocationService.getAllocation(allocationId);
    }

    @PatchMapping("/{allocationId}")
    @PreAuthorize("hasRole('INVENTORY_MANAGER')")
    public BatchShelfAllocationDto updateAllocation(@PathVariable Integer batchId,
            @PathVariable Integer allocationId,
            @Valid @RequestBody UpsertBatchShelfAllocationRequest request) {
        return allocationService.update(batchId, allocationId, request);
    }

    @DeleteMapping("/{allocationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('INVENTORY_MANAGER')")
    public void deleteAllocation(@PathVariable Integer batchId,
            @PathVariable Integer allocationId) {
        allocationService.delete(batchId, allocationId);
    }
}
