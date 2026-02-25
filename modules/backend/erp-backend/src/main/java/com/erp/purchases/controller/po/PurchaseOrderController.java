package com.erp.purchases.controller.po;

import com.erp.purchases.dto.po.PurchaseOrderDTO;
import com.erp.purchases.service.po.PurchaseOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/purchase-orders")
@RequiredArgsConstructor
public class PurchaseOrderController {

    private final PurchaseOrderService purchaseOrderService;

    @GetMapping
    // @PreAuthorize("hasRole('SUPPLIER_MANAGER')") // Temporarily disabled
    public ResponseEntity<List<PurchaseOrderDTO>> getAllPurchaseOrders() {
        List<PurchaseOrderDTO> pos = purchaseOrderService.getAllPurchaseOrders();
        return ResponseEntity.ok(pos);
    }

    @GetMapping("/receivable")
    public ResponseEntity<List<PurchaseOrderDTO>> getReceivablePurchaseOrders() {
        List<PurchaseOrderDTO> pos = purchaseOrderService.getReceivablePurchaseOrders();
        return ResponseEntity.ok(pos);
    }

    @GetMapping("/{id}")
    // @PreAuthorize("hasRole('SUPPLIER_MANAGER')") // Temporarily disabled
    public ResponseEntity<PurchaseOrderDTO> getPurchaseOrderById(@PathVariable Long id) {
        PurchaseOrderDTO po = purchaseOrderService.getPurchaseOrderById(id);
        return ResponseEntity.ok(po);
    }

    @PostMapping("/{id}/approve")
    // @PreAuthorize("hasRole('SUPPLIER_MANAGER')") // Temporarily disabled
    public ResponseEntity<PurchaseOrderDTO> approvePurchaseOrder(@PathVariable Long id) {
        PurchaseOrderDTO po = purchaseOrderService.approvePurchaseOrder(id);
        return ResponseEntity.ok(po);
    }

    @PostMapping("/{id}/cancel")
    // @PreAuthorize("hasRole('SUPPLIER_MANAGER')") // Temporarily disabled
    public ResponseEntity<PurchaseOrderDTO> cancelPurchaseOrder(@PathVariable Long id) {
        PurchaseOrderDTO po = purchaseOrderService.cancelPurchaseOrder(id);
        return ResponseEntity.ok(po);
    }
}
