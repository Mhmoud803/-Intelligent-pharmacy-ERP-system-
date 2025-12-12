package com.erp.controller.warehouse;

import com.erp.dto.warehouse.ApproveRequestDTO;
import com.erp.dto.warehouse.WarehouseRequestDTO;
import com.erp.service.warehouse.WarehouseRequestService;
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
    @PreAuthorize("hasRole('SUPPLIER_MANAGER')")
    public ResponseEntity<List<WarehouseRequestDTO>> getAllRequests() {
        List<WarehouseRequestDTO> requests = service.getAllRequests();
        return ResponseEntity.ok(requests);
    }

    @PostMapping
    // @PreAuthorize("hasRole('SUPPLIER_MANAGER')") // TODO: Re-enable after
    // authentication
    public ResponseEntity<WarehouseRequestDTO> createRequest(
            @RequestBody com.erp.purchases.dto.warehouse.CreateWarehouseRequestDTO createDTO) {
        WarehouseRequestDTO request = service.createRequest(createDTO);
        return ResponseEntity.ok(request);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('SUPPLIER_MANAGER')")
    public ResponseEntity<WarehouseRequestDTO> getRequestById(@PathVariable Long id) {
        WarehouseRequestDTO request = service.getRequestById(id);
        return ResponseEntity.ok(request);
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasRole('SUPPLIER_MANAGER')")
    public ResponseEntity<WarehouseRequestDTO> approveRequest(@PathVariable Long id) {
        WarehouseRequestDTO request = service.approveRequest(id);
        return ResponseEntity.ok(request);
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasRole('SUPPLIER_MANAGER')")
    public ResponseEntity<WarehouseRequestDTO> rejectRequest(
            @PathVariable Long id,
            @RequestBody(required = false) ApproveRequestDTO rejectRequest) {
        if (rejectRequest == null) {
            rejectRequest = new ApproveRequestDTO();
        }
        WarehouseRequestDTO request = service.rejectRequest(id, rejectRequest);
        return ResponseEntity.ok(request);
    }
}

