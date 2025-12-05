package com.erp.purchases.controller.supplier;

import com.erp.dto.supplier.SupplierCreateRequest;
import com.erp.dto.supplier.SupplierDTO;
import com.erp.dto.supplier.SupplierUpdateRequest;
import com.erp.purchases.service.supplier.SupplierService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/suppliers")
public class SupplierController {

    private final SupplierService supplierService;

    public SupplierController(SupplierService supplierService) {
        this.supplierService = supplierService;
    }

    @PostMapping
    @PreAuthorize("hasRole('SUPPLIER_MANAGER')")
    public ResponseEntity<SupplierDTO> createSupplier(@Valid @RequestBody SupplierCreateRequest request) {
        SupplierDTO supplier = supplierService.createSupplier(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(supplier);
    }

    @GetMapping
    @PreAuthorize("hasRole('SUPPLIER_MANAGER')")
    public ResponseEntity<List<SupplierDTO>> getAllSuppliers() {
        List<SupplierDTO> suppliers = supplierService.getAllSuppliers();
        return ResponseEntity.ok(suppliers);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('SUPPLIER_MANAGER')")
    public ResponseEntity<SupplierDTO> getSupplierById(@PathVariable Long id) {
        SupplierDTO supplier = supplierService.getSupplierById(id);
        return ResponseEntity.ok(supplier);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('SUPPLIER_MANAGER')")
    public ResponseEntity<SupplierDTO> updateSupplier(
            @PathVariable Long id,
            @Valid @RequestBody SupplierUpdateRequest request) {
        SupplierDTO supplier = supplierService.updateSupplier(id, request);
        return ResponseEntity.ok(supplier);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('SUPPLIER_MANAGER')")
    public ResponseEntity<Void> changeSupplierStatus(
            @PathVariable Long id,
            @RequestParam boolean active) {
        supplierService.changeSupplierStatus(id, active);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/search")
    @PreAuthorize("hasRole('SUPPLIER_MANAGER')")
    public ResponseEntity<List<SupplierDTO>> searchSuppliers(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String phone) {
        List<SupplierDTO> suppliers = supplierService.searchSuppliers(name, phone);
        return ResponseEntity.ok(suppliers);
    }
}

