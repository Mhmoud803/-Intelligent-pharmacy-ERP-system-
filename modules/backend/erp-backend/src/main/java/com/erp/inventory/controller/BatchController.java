package com.erp.inventory.controller;

import com.erp.inventory.dto.BatchClearanceRequest;
import com.erp.inventory.dto.BatchDto;
import com.erp.inventory.dto.UpsertBatchRequest;
import com.erp.inventory.enums.StockType;
import com.erp.inventory.service.BatchService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.time.LocalDate;

@RestController
@RequestMapping("/api/batches")
@org.springframework.web.bind.annotation.CrossOrigin(origins = "*")
public class BatchController {

    private final BatchService batchService;

    public BatchController(BatchService batchService) {
        this.batchService = batchService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('INVENTORY_VIEW','INVENTORY_MANAGER')")
    public Page<BatchDto> searchBatches(
            @RequestParam(value = "productId", required = false) Integer productId,
            @RequestParam(value = "locationId", required = false) Integer locationId,
            @RequestParam(value = "stockType", required = false) StockType stockType,
            @RequestParam(value = "expiryBefore", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expiryBefore,
            @RequestParam(value = "batchNumber", required = false) String batchNumber,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "20") int size,
            @RequestParam(value = "sort", defaultValue = "id,asc") String sort) {

        String[] sortParts = sort.split(",");
        String sortField = sortParts[0];
        Sort.Direction direction = sortParts.length > 1 && "desc".equalsIgnoreCase(sortParts[1])
                ? Sort.Direction.DESC
                : Sort.Direction.ASC;

        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortField));
        return batchService.searchBatches(productId, locationId, stockType, expiryBefore, batchNumber, pageable);
    }

    @GetMapping("/available-fefo")
    @PreAuthorize("hasAnyRole('INVENTORY_VIEW','INVENTORY_MANAGER')")
    public List<BatchDto> getAvailableBatchesFefo(
            @RequestParam("productId") Integer productId,
            @RequestParam("locationId") Integer locationId) {
        return batchService.getAvailableBatchesFefo(productId, locationId);
    }

    @GetMapping("/{batchId}/validate-for-sale")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('INVENTORY_VIEW','INVENTORY_MANAGER')")
    public void validateBatchForSale(@PathVariable Integer batchId) {
        batchService.validateBatchAvailableForSale(batchId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('INVENTORY_MANAGER')")
    public BatchDto createBatch(@Valid @RequestBody UpsertBatchRequest request) {
        return batchService.create(request);
    }

    @GetMapping("/{batchId}")
    @PreAuthorize("hasAnyRole('INVENTORY_VIEW','INVENTORY_MANAGER')")
    public BatchDto getBatch(@PathVariable Integer batchId) {
        return batchService.getBatch(batchId);
    }

    @PatchMapping("/{batchId}")
    @PreAuthorize("hasRole('INVENTORY_MANAGER')")
    public BatchDto updateBatch(@PathVariable Integer batchId,
            @Valid @RequestBody UpsertBatchRequest request) {
        return batchService.update(batchId, request);
    }

    @PostMapping("/{batchId}/clear")
    @PreAuthorize("hasRole('INVENTORY_MANAGER')")
    public BatchDto clearBatch(@PathVariable Integer batchId,
                              @Valid @RequestBody BatchClearanceRequest request) {
        return batchService.clearBatch(batchId, request);
    }

    @DeleteMapping("/{batchId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('INVENTORY_MANAGER')")
    public void deleteBatch(@PathVariable Integer batchId) {
        batchService.delete(batchId);
    }
}
