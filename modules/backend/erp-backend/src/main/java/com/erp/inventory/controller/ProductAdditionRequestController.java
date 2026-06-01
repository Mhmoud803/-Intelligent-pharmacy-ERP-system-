package com.erp.inventory.controller;

import com.erp.inventory.dto.CreateProductAdditionRequest;
import com.erp.inventory.dto.ProductAdditionRequestDTO;
import com.erp.inventory.service.ProductAdditionRequestService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/product-requests")
@org.springframework.web.bind.annotation.CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class ProductAdditionRequestController {

    private final ProductAdditionRequestService service;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'INVENTORY_MANAGER', 'PHARMACIST')")
    public ResponseEntity<ProductAdditionRequestDTO> createRequest(@RequestBody CreateProductAdditionRequest request) {
        return ResponseEntity.ok(service.createRequest(request));
    }

    @GetMapping("/assigned/{locationId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'WAREHOUSE_MANAGER', 'WAREHOUSE_CLERK')")
    public ResponseEntity<List<ProductAdditionRequestDTO>> getRequestsByAssignedLocation(@PathVariable UUID locationId) {
        return ResponseEntity.ok(service.getRequestsByAssignedLocation(locationId));
    }

    @PutMapping("/{id}/forward")
    @PreAuthorize("hasAnyRole('ADMIN', 'WAREHOUSE_MANAGER', 'WAREHOUSE_CLERK')")
    public ResponseEntity<ProductAdditionRequestDTO> forwardRequest(
            @PathVariable Long id,
            @RequestParam UUID locationId) {
        return ResponseEntity.ok(service.forwardRequest(id, locationId));
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('ADMIN', 'WAREHOUSE_MANAGER')")
    public ResponseEntity<ProductAdditionRequestDTO> approveRequest(
            @PathVariable Long id,
            @RequestParam UUID locationId,
            @RequestParam UUID productId) {
        return ResponseEntity.ok(service.approveRequest(id, locationId, productId));
    }
}
