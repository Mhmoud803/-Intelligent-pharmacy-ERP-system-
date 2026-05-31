package com.erp.warehouse.controller;

import com.erp.warehouse.dto.ReorderCheckResponse;
import com.erp.warehouse.service.ReorderService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/warehouse/reorder")
@CrossOrigin(origins = "*")
public class ReorderController {

    private final ReorderService reorderService;

    public ReorderController(ReorderService reorderService) {
        this.reorderService = reorderService;
    }

    @GetMapping("/{productId}/checks")
    public ResponseEntity<ReorderCheckResponse> checkReorder(
            @PathVariable UUID productId,
            @RequestParam(value = "warehouseId") Long warehouseId) {

        boolean needsReorder = reorderService.checkReorderNeeded(productId, warehouseId);
        int threshold = reorderService.getThreshold(productId);

        ReorderCheckResponse response = new ReorderCheckResponse(
                productId,
                warehouseId,
                needsReorder,
                threshold);

        return ResponseEntity.ok(response);
    }
}
