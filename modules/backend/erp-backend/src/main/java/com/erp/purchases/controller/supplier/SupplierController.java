package com.erp.purchases.controller.supplier;

import com.erp.purchases.dto.supplier.SupplierAnalyticsResponseDTO;
import com.erp.purchases.dto.supplier.SupplierCreateRequest;
import com.erp.purchases.dto.supplier.SupplierDTO;
import com.erp.purchases.dto.supplier.SupplierUpdateRequest;
import com.erp.purchases.service.supplier.SupplierAnalyticsService;
import com.erp.purchases.service.supplier.SupplierService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/purchases/suppliers")
@org.springframework.web.bind.annotation.CrossOrigin(origins = "*")
public class SupplierController {

    private final SupplierService supplierService;
    private final SupplierAnalyticsService supplierAnalyticsService;

    public SupplierController(SupplierService supplierService,
                              SupplierAnalyticsService supplierAnalyticsService) {
        this.supplierService = supplierService;
        this.supplierAnalyticsService = supplierAnalyticsService;
    }

    @PostMapping
    public ResponseEntity<SupplierDTO> createSupplier(@Valid @RequestBody SupplierCreateRequest request) {
        SupplierDTO supplier = supplierService.createSupplier(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(supplier);
    }

    @GetMapping
    public ResponseEntity<List<SupplierDTO>> getAllSuppliers() {
        List<SupplierDTO> suppliers = supplierService.getAllSuppliers();
        return ResponseEntity.ok(suppliers);
    }

    @GetMapping("/lookup")
    public ResponseEntity<List<com.erp.common.dto.LookupDto>> getSupplierLookups() {
        return ResponseEntity.ok(supplierService.findAllLookups());
    }

    @GetMapping("/{id}")
    public ResponseEntity<SupplierDTO> getSupplierById(@PathVariable Long id) {
        SupplierDTO supplier = supplierService.getSupplierById(id);
        return ResponseEntity.ok(supplier);
    }

    @PatchMapping("/{id}")
    public ResponseEntity<SupplierDTO> updateSupplier(
            @PathVariable Long id,
            @Valid @RequestBody SupplierUpdateRequest request) {
        SupplierDTO supplier = supplierService.updateSupplier(id, request);
        return ResponseEntity.ok(supplier);
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<Void> changeSupplierStatus(
            @PathVariable Long id,
            @RequestParam boolean active) {
        supplierService.changeSupplierStatus(id, active);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/search")
    public ResponseEntity<List<SupplierDTO>> searchSuppliers(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String phone) {
        List<SupplierDTO> suppliers = supplierService.searchSuppliers(name, phone);
        return ResponseEntity.ok(suppliers);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteSupplier(@PathVariable Long id) {
        supplierService.deleteSupplier(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/analytics")
    public ResponseEntity<SupplierAnalyticsResponseDTO> getSupplierAnalytics() {
        return ResponseEntity.ok(supplierAnalyticsService.getSupplierAnalytics());
    }

    @PostMapping("/analytics/sync")
    public ResponseEntity<SupplierAnalyticsResponseDTO> refreshSupplierAnalytics() {
        return ResponseEntity.ok(supplierAnalyticsService.refreshSupplierAnalytics());
    }
}
