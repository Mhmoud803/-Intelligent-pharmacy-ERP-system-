package com.erp.warehouse.controller;

import com.erp.purchases.dto.po.PurchaseOrderDTO;
import com.erp.warehouse.service.ExternalPOReceivingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/warehouse/receiving/pos")
@CrossOrigin(origins = "*")
public class ExternalPOReceivingController {

    private final ExternalPOReceivingService receivingService;

    public ExternalPOReceivingController(ExternalPOReceivingService receivingService) {
        this.receivingService = receivingService;
    }

    @GetMapping
    public List<PurchaseOrderDTO> getPOsReadyForReceiving() {
        return receivingService.getPOsReadyForReceiving();
    }

    @PostMapping("/{poId}/accept")
    public ResponseEntity<Void> acceptPO(@PathVariable Long poId, @RequestBody com.erp.warehouse.dto.BatchReceiptRequestDTO request) {
        receivingService.acceptPO(poId, request);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{poId}/decline")
    public ResponseEntity<Void> declinePO(@PathVariable Long poId) {
        receivingService.declinePO(poId);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{poId}/mark-damaged")
    public ResponseEntity<Void> markAsDamaged(@PathVariable Long poId, @RequestBody com.erp.warehouse.dto.BatchReceiptRequestDTO request) {
        receivingService.markAsDamaged(poId, request);
        return ResponseEntity.ok().build();
    }
}
