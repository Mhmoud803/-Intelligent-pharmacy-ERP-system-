package com.erp.warehouse.controller;

import com.erp.warehouse.dto.ReceiveWarehouseReturnRequest;
import com.erp.warehouse.dto.UpdateReturnStatusRequest;
import com.erp.warehouse.dto.WarehouseReturnDTO;
import com.erp.warehouse.service.WarehouseReturnService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/warehouse/returns")
@RequiredArgsConstructor
public class WarehouseReturnController {

    private final WarehouseReturnService warehouseReturnService;

    @PostMapping
    public ResponseEntity<WarehouseReturnDTO> createReturn(@RequestBody ReceiveWarehouseReturnRequest request) {
        return ResponseEntity.ok(warehouseReturnService.createReturn(request));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<WarehouseReturnDTO> updateStatus(
            @PathVariable Long id,
            @RequestBody UpdateReturnStatusRequest request) {
        return ResponseEntity.ok(warehouseReturnService.updateReturnStatus(id, request));
    }

    @GetMapping
    public ResponseEntity<List<WarehouseReturnDTO>> getAllReturns() {
        return ResponseEntity.ok(warehouseReturnService.getAllReturns());
    }

    @GetMapping("/pending-transfers")
    @PreAuthorize("hasAnyRole('ADMIN', 'WAREHOUSE_MANAGER', 'WAREHOUSE_CLERK')")
    public ResponseEntity<List<com.erp.warehouse.dto.StockTransferDTO>> getPendingReturnedTransfers() {
        return ResponseEntity.ok(warehouseReturnService.getPendingReturnedTransfers());
    }

    @PostMapping("/{transferId}/process")
    @PreAuthorize("hasAnyRole('ADMIN', 'WAREHOUSE_MANAGER', 'WAREHOUSE_CLERK')")
    public ResponseEntity<Void> processReturnedTransfer(
            @PathVariable Long transferId,
            @RequestBody com.erp.warehouse.dto.WarehouseReturnProcessRequest request) {
        warehouseReturnService.processReturnedTransfer(transferId, request);
        return ResponseEntity.ok().build();
    }
}
