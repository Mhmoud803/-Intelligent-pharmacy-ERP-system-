package com.erp.purchases.controller.po;

import com.erp.purchases.dto.po.POReceiptDTO;
import com.erp.purchases.dto.po.PurchaseOrderDTO;
import com.erp.purchases.dto.po.PurchaseOrderRequestDTO;
import com.erp.purchases.service.po.PurchaseOrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

import java.util.List;

@RestController
@RequestMapping("/api/purchases/orders")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('PURCHASES_OFFICER', 'GENERAL_MANAGER', 'ADMIN')")
public class PurchaseOrderController {

    private final PurchaseOrderService purchaseOrderService;

    @GetMapping
    public ResponseEntity<List<PurchaseOrderDTO>> getAllPurchaseOrders() {
        List<PurchaseOrderDTO> pos = purchaseOrderService.getAllPurchaseOrders();
        return ResponseEntity.ok(pos);
    }

    @GetMapping("/returned")
    public ResponseEntity<List<PurchaseOrderDTO>> getReturnedPOs() {
        return ResponseEntity.ok(purchaseOrderService.getReturnedPOs());
    }

    @GetMapping("/receivable")
    public ResponseEntity<List<PurchaseOrderDTO>> getReceivablePurchaseOrders() {
        List<PurchaseOrderDTO> pos = purchaseOrderService.getReceivablePurchaseOrders();
        return ResponseEntity.ok(pos);
    }

    @GetMapping("/{id}")
    public ResponseEntity<PurchaseOrderDTO> getPurchaseOrderById(@PathVariable Long id) {
        PurchaseOrderDTO po = purchaseOrderService.getPurchaseOrderById(id);
        return ResponseEntity.ok(po);
    }

    @PostMapping
    public ResponseEntity<PurchaseOrderDTO> createDraftPO(@Valid @RequestBody PurchaseOrderRequestDTO request) {
        PurchaseOrderDTO po = purchaseOrderService.createDraftPO(request);
        return ResponseEntity.ok(po);
    }

    @PostMapping("/{id}/receive")
    public ResponseEntity<PurchaseOrderDTO> receivePO(@PathVariable Long id, @RequestBody POReceiptDTO receipt) {
        PurchaseOrderDTO po = purchaseOrderService.receivePO(id, receipt);
        return ResponseEntity.ok(po);
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<PurchaseOrderDTO> approvePurchaseOrder(@PathVariable Long id) {
        PurchaseOrderDTO po = purchaseOrderService.approvePurchaseOrder(id);
        return ResponseEntity.ok(po);
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<PurchaseOrderDTO> cancelPurchaseOrder(@PathVariable Long id) {
        PurchaseOrderDTO po = purchaseOrderService.cancelPurchaseOrder(id);
        return ResponseEntity.ok(po);
    }

    @PostMapping("/{id}/supplier-return-response")
    public ResponseEntity<PurchaseOrderDTO> handleSupplierReturnResponse(@PathVariable Long id, @RequestParam String outcome) {
        PurchaseOrderDTO po = purchaseOrderService.handleSupplierReturnResponse(id, outcome);
        return ResponseEntity.ok(po);
    }
}

