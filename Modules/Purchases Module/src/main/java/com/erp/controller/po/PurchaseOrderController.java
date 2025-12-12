package com.erp.controller.po;

<<<<<<< Updated upstream:Modules/Purchases Module/src/main/java/com/erp/controller/po/PurchaseOrderController.java
import com.erp.dto.rfq.PODTO;
import com.erp.exception.ResourceNotFoundException;
import com.erp.repository.PurchaseOrderRepository;
import com.erp.entity.PurchaseOrder;
=======
import com.erp.purchases.dto.rfq.PODTO;
import com.erp.purchases.exception.ResourceNotFoundException;
import com.erp.purchases.repository.PurchaseOrderRepository;
import com.erp.purchases.service.PurchaseOrderService;
import com.erp.purchases.entity.PurchaseOrder;
>>>>>>> Stashed changes:modules/backend/erp-backend/src/main/java/com/erp/purchases/controller/po/PurchaseOrderController.java
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/purchase-orders")
public class PurchaseOrderController {

    private final PurchaseOrderService purchaseOrderService;
    private final com.erp.purchases.repository.SupplierRepository supplierRepository;

    public PurchaseOrderController(PurchaseOrderService purchaseOrderService,
            com.erp.purchases.repository.SupplierRepository supplierRepository) {
        this.purchaseOrderService = purchaseOrderService;
        this.supplierRepository = supplierRepository;
    }

    @GetMapping
    public ResponseEntity<List<PODTO>> getAllPurchaseOrders() {
        List<PurchaseOrder> pos = purchaseOrderService.getAllPurchaseOrders();
        List<PODTO> dtos = pos.stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }

    @PostMapping
    public ResponseEntity<PODTO> createPurchaseOrder(
            @RequestBody com.erp.purchases.dto.po.CreatePurchaseOrderDTO createDTO) {
        PurchaseOrder createdPO = purchaseOrderService.createPO(createDTO);
        return ResponseEntity.ok(mapToDTO(createdPO));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PODTO> getPurchaseOrderById(@PathVariable Long id) {
        // For now, returning empty, but should ideally use logic from Service if
        // implemented
        return ResponseEntity.ok(new PODTO());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePurchaseOrder(@PathVariable Long id) {
        purchaseOrderService.deletePO(id);
        return ResponseEntity.noContent().build();
    }

    private PODTO mapToDTO(PurchaseOrder po) {
        PODTO dto = new PODTO();
        dto.setPoId(po.getPoId());
        dto.setOrderDate(po.getOrderDate());
        dto.setCreatedDate(po.getOrderDate()); // Mapping orderDate to createdDate
        dto.setTotalAmount(po.getTotalAmount());

        dto.setStatus(po.getStatus() != null ? po.getStatus().name() : "PENDING");
        dto.setExpectedDate(po.getExpectedDate());
        dto.setWarehouse(po.getWarehouse());
        dto.setPaymentTerms(po.getPaymentTerms());
        dto.setNotes(po.getNotes());

        dto.setSupplierId(po.getSupplierId() != null ? po.getSupplierId().longValue() : null);
<<<<<<< Updated upstream:Modules/Purchases Module/src/main/java/com/erp/controller/po/PurchaseOrderController.java
        dto.setRfqId(po.getRfqId());
=======

        if (po.getSupplierId() != null) {
            supplierRepository.findById(po.getSupplierId().longValue())
                    .ifPresent(supplier -> dto.setSupplierName(supplier.getSupplierName()));
        }

        // Map Hidden RFQ ID from poNumber
        if (po.getPoNumber() != null) {
            dto.setRfqId(po.getPoNumber().longValue());
        }
>>>>>>> Stashed changes:modules/backend/erp-backend/src/main/java/com/erp/purchases/controller/po/PurchaseOrderController.java
        return dto;
    }
}

