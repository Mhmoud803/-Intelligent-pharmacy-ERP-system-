package com.erp.purchases.controller.po;

import com.erp.purchases.dto.rfq.PODTO;
import com.erp.purchases.exception.ResourceNotFoundException;
import com.erp.purchases.repository.PurchaseOrderRepository;
import com.erp.purchases.entity.PurchaseOrder;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/purchase-orders")
public class PurchaseOrderController {

    private final PurchaseOrderRepository purchaseOrderRepository;

    public PurchaseOrderController(
            PurchaseOrderRepository purchaseOrderRepository) {
        this.purchaseOrderRepository = purchaseOrderRepository;
    }

    @GetMapping
    @PreAuthorize("hasRole('SUPPLIER_MANAGER')")
    public ResponseEntity<List<PODTO>> getAllPurchaseOrders() {
        List<PurchaseOrder> pos = purchaseOrderRepository.findAll();
        List<PODTO> dtos = pos.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('SUPPLIER_MANAGER')")
    public ResponseEntity<PODTO> getPurchaseOrderById(@PathVariable Long id) {
        PurchaseOrder po = purchaseOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Purchase Order not found with id: " + id));
        return ResponseEntity.ok(mapToDTO(po));
    }

    private PODTO mapToDTO(PurchaseOrder po) {
        PODTO dto = new PODTO();
        dto.setPoId(po.getPoId());
        dto.setOrderDate(po.getOrderDate());
        dto.setSupplierId(po.getSupplierId() != null ? po.getSupplierId().longValue() : null);
        return dto;
    }
}
