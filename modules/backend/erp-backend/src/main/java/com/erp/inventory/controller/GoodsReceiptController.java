package com.erp.inventory.controller;

import com.erp.inventory.dto.IncomingTransferDTO;
import com.erp.inventory.service.GoodsReceiptService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController("inventoryGoodsReceiptController")
@RequestMapping("/api/inventory/transfers")
@org.springframework.web.bind.annotation.CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class GoodsReceiptController {

    private final GoodsReceiptService service;

    @GetMapping("/incoming")
    @PreAuthorize("hasAnyRole('ADMIN', 'INVENTORY_MANAGER', 'PHARMACIST')")
    public ResponseEntity<List<IncomingTransferDTO>> getIncomingTransfers(@RequestParam UUID locationId) {
        return ResponseEntity.ok(service.getIncomingTransfers(locationId));
    }

    @PostMapping("/{id}/accept")
    @PreAuthorize("hasAnyRole('ADMIN', 'INVENTORY_MANAGER', 'PHARMACIST')")
    public ResponseEntity<Void> acceptTransfer(@PathVariable Long id) {
        service.acceptTransfer(id);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/deny")
    @PreAuthorize("hasAnyRole('ADMIN', 'INVENTORY_MANAGER', 'PHARMACIST')")
    public ResponseEntity<Void> denyTransfer(@PathVariable Long id) {
        service.denyTransfer(id);
        return ResponseEntity.ok().build();
    }
}
