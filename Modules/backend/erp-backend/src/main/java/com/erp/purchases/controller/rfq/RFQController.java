package com.erp.purchases.controller.rfq;

import com.erp.purchases.dto.rfq.*;
import com.erp.purchases.service.rfq.RFQService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/rfq")
public class RFQController {

    private final RFQService rfqService;

    public RFQController(RFQService rfqService) {
        this.rfqService = rfqService;
    }

    @PostMapping
    // @PreAuthorize("hasRole('SUPPLIER_MANAGER')") // TODO: Re-enable after implementing authentication
    public ResponseEntity<RFQDTO> createRFQ(@Valid @RequestBody CreateRFQRequest request) {
        RFQDTO rfq = rfqService.createRFQ(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(rfq);
    }

    @GetMapping
    // @PreAuthorize("hasRole('SUPPLIER_MANAGER')") // TODO: Re-enable after implementing authentication
    public ResponseEntity<List<RFQDTO>> getAllRFQs() {
        List<RFQDTO> rfqs = rfqService.getAllRFQs();
        return ResponseEntity.ok(rfqs);
    }

    @GetMapping("/{id}")
    // @PreAuthorize("hasRole('SUPPLIER_MANAGER')") // TODO: Re-enable after implementing authentication
    public ResponseEntity<RFQDTO> getRFQById(@PathVariable Long id) {
        RFQDTO rfq = rfqService.getRFQById(id);
        return ResponseEntity.ok(rfq);
    }

    @PostMapping("/{id}/items")
    // @PreAuthorize("hasRole('SUPPLIER_MANAGER')") // TODO: Re-enable after implementing authentication
    public ResponseEntity<RFQItemDTO> addItemToRFQ(
            @PathVariable Long id,
            @Valid @RequestBody RFQItemCreateRequest request) {
        RFQItemDTO item = rfqService.addItemToRFQ(id, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(item);
    }

    @PutMapping("/items/{itemId}")
    // @PreAuthorize("hasRole('SUPPLIER_MANAGER')") // TODO: Re-enable after implementing authentication
    public ResponseEntity<RFQItemDTO> updateRFQItem(
            @PathVariable Long itemId,
            @Valid @RequestBody RFQItemUpdateRequest request) {
        RFQItemDTO item = rfqService.updateRFQItem(itemId, request);
        return ResponseEntity.ok(item);
    }

    @DeleteMapping("/items/{itemId}")
    // @PreAuthorize("hasRole('SUPPLIER_MANAGER')") // TODO: Re-enable after implementing authentication
    public ResponseEntity<Void> deleteRFQItem(@PathVariable Long itemId) {
        rfqService.deleteRFQItem(itemId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/convert-to-po")
    // @PreAuthorize("hasRole('SUPPLIER_MANAGER')") // TODO: Re-enable after implementing authentication
    public ResponseEntity<PODTO> convertRFQToPO(@PathVariable Long id) {
        PODTO po = rfqService.convertRFQToPO(id);
        return ResponseEntity.status(HttpStatus.CREATED).body(po);
    }
}
