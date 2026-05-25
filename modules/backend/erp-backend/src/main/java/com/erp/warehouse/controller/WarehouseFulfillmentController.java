package com.erp.warehouse.controller;

import com.erp.warehouse.domain.InventoryWarehouseRequest;
import com.erp.warehouse.repo.InventoryWarehouseRequestRepository;
import com.erp.warehouse.service.WarehouseFulfillmentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import com.erp.warehouse.dto.WarehouseRequestResponseDTO;

@RestController
@RequestMapping("/api/warehouse/fulfillment/requests")
@CrossOrigin(origins = "*")
public class WarehouseFulfillmentController {

    private final InventoryWarehouseRequestRepository requestRepository;
    private final WarehouseFulfillmentService fulfillmentService;

    public WarehouseFulfillmentController(InventoryWarehouseRequestRepository requestRepository, WarehouseFulfillmentService fulfillmentService) {
        this.requestRepository = requestRepository;
        this.fulfillmentService = fulfillmentService;
    }

    @GetMapping
    public ResponseEntity<List<WarehouseRequestResponseDTO>> listIncomingRequests() {
        return ResponseEntity.ok(fulfillmentService.getRequestsWithDetails());
    }

    @PostMapping("/{id}/fulfill")
    public ResponseEntity<Void> fulfillRequest(@PathVariable Long id) {
        fulfillmentService.manualFulfill(id);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/purchase")
    public ResponseEntity<Void> requestPurchase(@RequestBody PurchaseRequestPayload payload) {
        fulfillmentService.manualPurchase(payload.getProductId(), payload.getRequestedQty(), payload.getSupplierId());
        return ResponseEntity.ok().build();
    }

    @GetMapping("/transfers/dispatched")
    public ResponseEntity<List<com.erp.warehouse.dto.StockTransferDTO>> getDispatchedTransfers() {
        return ResponseEntity.ok(fulfillmentService.getDispatchedTransfers());
    }

    // Temporary internal class for DTO payload mapping
    public static class PurchaseRequestPayload {
        private Integer productId;
        private Integer requestedQty;
        private Integer supplierId;

        // Getters and Setters
        public Integer getProductId() { return productId; }
        public void setProductId(Integer productId) { this.productId = productId; }
        public Integer getRequestedQty() { return requestedQty; }
        public void setRequestedQty(Integer requestedQty) { this.requestedQty = requestedQty; }
        public Integer getSupplierId() { return supplierId; }
        public void setSupplierId(Integer supplierId) { this.supplierId = supplierId; }
    }
}
