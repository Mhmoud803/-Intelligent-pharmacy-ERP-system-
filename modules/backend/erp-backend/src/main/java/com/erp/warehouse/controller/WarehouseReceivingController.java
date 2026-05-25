package com.erp.warehouse.controller;

import com.erp.warehouse.dto.WarehousePurchaseOrderDTO;
import com.erp.warehouse.service.WarehouseReceivingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/warehouse/purchases")
public class WarehouseReceivingController {

    private final WarehouseReceivingService receivingService;

    public WarehouseReceivingController(WarehouseReceivingService receivingService) {
        this.receivingService = receivingService;
    }

    @GetMapping("/incoming")
    public ResponseEntity<List<WarehousePurchaseOrderDTO>> getIncomingPurchaseOrders() {
        return ResponseEntity.ok(receivingService.getIncomingPurchaseOrders());
    }

    @PostMapping("/{poId}/receive")
    public ResponseEntity<Void> acceptPurchaseOrder(@PathVariable Long poId) {
        receivingService.acceptPurchaseOrder(poId);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{poId}/reject")
    public ResponseEntity<Void> rejectPurchaseOrder(@PathVariable Long poId, @RequestBody Map<String, String> payload) {
        String reason = payload.get("reason");
        if (reason == null || reason.trim().isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        receivingService.rejectPurchaseOrder(poId, reason);
        return ResponseEntity.ok().build();
    }
}
