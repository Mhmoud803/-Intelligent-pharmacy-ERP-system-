package com.erp.inventory.controller;

import com.erp.inventory.entity.WarehouseStock;
import com.erp.inventory.repository.WarehouseStockRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/warehouse/stock")
@RequiredArgsConstructor
public class WarehouseStockController {

    private final com.erp.warehouse.service.WarehouseStockService warehouseStockService;
    private final com.erp.security.service.TenantLocationAccess tenantLocationAccess;

    /**
     * Retrieves aggregated stock dynamically mapped from the true source (batches table).
     * Because of the TenantFilterAspect, this will automatically append "WHERE location_id = ?"
     * restricted to the user's bound ThreadLocal locationId.
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('WAREHOUSE_CLERK', 'INVENTORY_MANAGER', 'GENERAL_MANAGER', 'ADMIN')")
    public ResponseEntity<List<com.erp.warehouse.dto.WarehouseProductSumDto>> getWarehouseStock() {
        java.util.UUID effectiveLocationId = tenantLocationAccess.requireAssignedLocation();
        return ResponseEntity.ok(warehouseStockService.getProductSumsByLocation(effectiveLocationId));
    }
}
