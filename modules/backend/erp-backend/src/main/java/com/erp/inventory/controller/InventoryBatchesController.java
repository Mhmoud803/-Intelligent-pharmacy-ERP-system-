package com.erp.inventory.controller;

import com.erp.inventory.dto.InventoryBatchDTO;
import com.erp.inventory.service.InventoryBatchesService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/inventory/active-batches")
@RequiredArgsConstructor
public class InventoryBatchesController {

    private final InventoryBatchesService inventoryBatchesService;

    @GetMapping
    public ResponseEntity<List<InventoryBatchDTO>> getActiveBatchesByLocation(@RequestParam UUID locationId) {
        List<InventoryBatchDTO> batches = inventoryBatchesService.getActiveBatchesByLocation(locationId);
        return ResponseEntity.ok(batches);
    }
}
