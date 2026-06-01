package com.erp.inventory.controller;

import com.erp.inventory.entity.PharmacyInventory;
import com.erp.inventory.repository.PharmacyInventoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/pharmacy/inventory")
@RequiredArgsConstructor
public class PharmacyInventoryController {

    private final PharmacyInventoryRepository pharmacyInventoryRepository;

    /**
     * Because of the TenantFilterAspect, this will automatically append "WHERE location_id = ?"
     * restricted to the user's bound ThreadLocal locationId.
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('PHARMACIST', 'INVENTORY_MANAGER', 'GENERAL_MANAGER', 'ADMIN')")
    public ResponseEntity<List<PharmacyInventory>> getPharmacyInventory() {
        return ResponseEntity.ok(pharmacyInventoryRepository.findAll());
    }
}
