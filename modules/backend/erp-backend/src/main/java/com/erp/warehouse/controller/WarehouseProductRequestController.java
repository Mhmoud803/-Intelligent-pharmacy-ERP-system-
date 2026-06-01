package com.erp.warehouse.controller;

import com.erp.inventory.dto.EvaluateProductAdditionRequest;
import com.erp.inventory.dto.ProductAdditionRequestDTO;
import com.erp.inventory.service.ProductAdditionRequestService;
import com.erp.security.service.TenantLocationAccess;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/warehouse/requests")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class WarehouseProductRequestController {

    private final ProductAdditionRequestService productAdditionRequestService;
    private final TenantLocationAccess tenantLocationAccess;

    @PostMapping("/evaluate")
    @PreAuthorize("hasAnyRole('ADMIN', 'WAREHOUSE_MANAGER', 'GENERAL_MANAGER', 'WAREHOUSE_CLERK')")
    public ResponseEntity<ProductAdditionRequestDTO> evaluateRequest(
            @RequestParam(value = "locationId", required = false) UUID locationId,
            @Valid @RequestBody EvaluateProductAdditionRequest request) {
        UUID effectiveLocationId = tenantLocationAccess.resolveForRead(locationId);
        return ResponseEntity.ok(productAdditionRequestService.evaluateRequest(
                request.requestId(), effectiveLocationId, request.product()));
    }
}
