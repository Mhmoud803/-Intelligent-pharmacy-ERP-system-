package com.erp.inventory.controller;

import com.erp.inventory.service.InventoryTransferService;
import com.erp.warehouse.domain.StockTransfer;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/inventory/transfers")
@CrossOrigin(origins = "*")
public class InventoryTransferController {

    private final InventoryTransferService transferService;

    public InventoryTransferController(InventoryTransferService transferService) {
        this.transferService = transferService;
    }

    @GetMapping("/incoming")
    public ResponseEntity<List<com.erp.warehouse.dto.StockTransferDTO>> getIncomingTransfers(@RequestParam UUID locationId) {
        return ResponseEntity.ok(transferService.getIncomingTransfers(locationId));
    }

    @PostMapping("/{id}/accept")
    public ResponseEntity<Void> acceptTransfer(@PathVariable Long id) {
        transferService.acceptTransfer(id);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/deny")
    public ResponseEntity<Void> denyTransfer(@PathVariable Long id) {
        transferService.denyTransfer(id);
        return ResponseEntity.ok().build();
    }
}
