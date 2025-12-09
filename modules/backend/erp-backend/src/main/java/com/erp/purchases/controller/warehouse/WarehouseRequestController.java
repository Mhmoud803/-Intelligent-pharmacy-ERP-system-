package com.erp.purchases.controller.warehouse;

import com.erp.purchases.dto.warehouse.ApproveRequestDTO;
import com.erp.purchases.dto.warehouse.WarehouseRequestDTO;
import com.erp.purchases.service.warehouse.WarehouseRequestService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/warehouse-requests")
@RequiredArgsConstructor
public class WarehouseRequestController {

    private final WarehouseRequestService service;

    @GetMapping
    // @PreAuthorize("hasRole('SUPPLIER_MANAGER')") // TODO: Re-enable after
    // implementing authentication
    public ResponseEntity<List<WarehouseRequestDTO>> getAllRequests() {
        List<WarehouseRequestDTO> requests = service.getAllRequests();
        return ResponseEntity.ok(requests);
    }

    @GetMapping("/{id}")
    // @PreAuthorize("hasRole('SUPPLIER_MANAGER')") // TODO: Re-enable after
    // implementing authentication
    public ResponseEntity<WarehouseRequestDTO> getRequestById(@PathVariable Long id) {
        WarehouseRequestDTO request = service.getRequestById(id);
        return ResponseEntity.ok(request);
    }

    @PostMapping("/{id}/approve")
    // @PreAuthorize("hasRole('SUPPLIER_MANAGER')") // TODO: Re-enable after
    // implementing authentication
    public ResponseEntity<WarehouseRequestDTO> approveRequest(@PathVariable Long id) {
        WarehouseRequestDTO request = service.approveRequest(id);
        return ResponseEntity.ok(request);
    }

    @PostMapping("/{id}/reject")
    // @PreAuthorize("hasRole('SUPPLIER_MANAGER')") // TODO: Re-enable after
    // implementing authentication
    public ResponseEntity<WarehouseRequestDTO> rejectRequest(
            @PathVariable Long id,
            @RequestBody(required = false) ApproveRequestDTO rejectRequest) {
        if (rejectRequest == null) {
            rejectRequest = new ApproveRequestDTO();
        }
        WarehouseRequestDTO request = service.rejectRequest(id, rejectRequest);
        return ResponseEntity.ok(request);
    }

    @PostMapping("/{id}/convert-to-rfq")
    // @PreAuthorize("hasRole('SUPPLIER_MANAGER')") // TODO: Re-enable after
    // implementing authentication
    public ResponseEntity<WarehouseRequestDTO> convertToRFQ(@PathVariable Long id) {
        WarehouseRequestDTO request = service.convertToRFQ(id);
        return ResponseEntity.ok(request);
    }
}
