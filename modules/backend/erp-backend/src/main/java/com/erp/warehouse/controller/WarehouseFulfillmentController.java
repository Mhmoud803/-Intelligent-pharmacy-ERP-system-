package com.erp.warehouse.controller;

import com.erp.warehouse.domain.InventoryWarehouseRequest;
import com.erp.warehouse.repo.InventoryWarehouseRequestRepository;
import com.erp.warehouse.service.WarehouseFulfillmentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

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
    public ResponseEntity<List<WarehouseRequestResponseDTO>> listIncomingRequests(
            @RequestParam(value = "locationId", required = false) UUID locationId) {
        return ResponseEntity.ok(fulfillmentService.getRequestsWithDetails(locationId));
    }

    @PostMapping("/{id}/fulfill")
    public ResponseEntity<Void> fulfillRequest(@PathVariable Long id) {
        fulfillmentService.manualFulfill(id);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/forward")
    public ResponseEntity<Void> forwardToMainWarehouse(@PathVariable Long id) {
        fulfillmentService.forwardToMainWarehouse(id);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/escalate-to-purchases")
    public ResponseEntity<Void> escalateToPurchases(@PathVariable Long id) {
        fulfillmentService.escalateToPurchases(id);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/transfers/dispatched")
    public ResponseEntity<List<com.erp.warehouse.dto.StockTransferDTO>> getDispatchedTransfers(
            @RequestParam(value = "locationId", required = false) UUID locationId) {
        return ResponseEntity.ok(fulfillmentService.getDispatchedTransfers(locationId));
    }

    @GetMapping("/transfers/incoming")
    public ResponseEntity<List<com.erp.warehouse.dto.StockTransferDTO>> getIncomingTransfers(
            @RequestParam(value = "locationId") UUID locationId) {
        return ResponseEntity.ok(fulfillmentService.getIncomingTransfers(locationId));
    }

    @PostMapping("/transfers/{id}/receive")
    public ResponseEntity<Void> receiveTransfer(@PathVariable Long id) {
        fulfillmentService.receiveTransferFromWarehouse(id);
        return ResponseEntity.ok().build();
    }

}
