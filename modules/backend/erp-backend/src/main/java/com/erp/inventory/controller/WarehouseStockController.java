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

    private final WarehouseStockRepository warehouseStockRepository;

    /**
     * Because of the TenantFilterAspect, this will automatically append "WHERE location_id = ?"
     * restricted to the user's bound ThreadLocal locationId.
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('WAREHOUSE_CLERK', 'INVENTORY_MANAGER', 'GENERAL_MANAGER', 'ADMIN')")
    public ResponseEntity<List<WarehouseStock>> getWarehouseStock() {
        return ResponseEntity.ok(warehouseStockRepository.findAll());
    }
}
