package com.erp.warehouse.controller;

import com.erp.warehouse.domain.Warehouse;
import com.erp.warehouse.dto.CreateWarehouseRequest;
import com.erp.warehouse.dto.CreateSubWarehouseRequest;
import com.erp.warehouse.dto.DashboardResponse;
import com.erp.warehouse.dto.SubWarehouseResponse;
import com.erp.warehouse.dto.WarehouseResponse;
import com.erp.warehouse.mapper.WarehouseMapper;
import com.erp.warehouse.dto.WarehouseBatchDto;
import com.erp.warehouse.dto.WarehouseProductMasterDto;
import com.erp.warehouse.dto.WarehouseProductSumDto;
import com.erp.security.service.TenantLocationAccess;
import com.erp.warehouse.service.DashboardService;
import com.erp.warehouse.service.WarehouseProductService;
import com.erp.warehouse.service.WarehouseStockService;
import com.erp.warehouse.service.WarehouseService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/warehouse")
@CrossOrigin(origins = "*")
public class WarehouseController {

    private final WarehouseService warehouseService;
    private final DashboardService dashboardService;
    private final WarehouseStockService warehouseStockService;
    private final TenantLocationAccess tenantLocationAccess;
    private final WarehouseProductService warehouseProductService;

    public WarehouseController(WarehouseService warehouseService,
                               DashboardService dashboardService,
                               WarehouseStockService warehouseStockService,
                               TenantLocationAccess tenantLocationAccess,
                               WarehouseProductService warehouseProductService) {
        this.warehouseService = warehouseService;
        this.dashboardService = dashboardService;
        this.warehouseStockService = warehouseStockService;
        this.tenantLocationAccess = tenantLocationAccess;
        this.warehouseProductService = warehouseProductService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<DashboardResponse> getDashboard() {
        return ResponseEntity.ok(dashboardService.getDashboard());
    }

    @GetMapping
    public ResponseEntity<List<WarehouseResponse>> listWarehouses() {
        List<Warehouse> warehouses = warehouseService.getAll();
        return ResponseEntity.ok(WarehouseMapper.toResponseList(warehouses));
    }

    @GetMapping("/lookup")
    public ResponseEntity<List<com.erp.common.dto.LookupDto>> getWarehouseLookups() {
        return ResponseEntity.ok(warehouseService.findAllLookups());
    }

    @PostMapping
    public ResponseEntity<WarehouseResponse> createWarehouse(
            @Valid @RequestBody CreateWarehouseRequest request) {

        Warehouse warehouse = warehouseService.create(
                request.name(),
                request.location(),
                request.capacity(),
                request.locationId());

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(WarehouseMapper.toResponse(warehouse));
    }

    /**
     * Create a new sub-warehouse (not a branch).
     * Auto-generates a Location(WAREHOUSE) UUID and seeds StockLevels for all products.
     * Restricted to ADMIN and WAREHOUSE_MANAGER roles.
     */
    @PostMapping("/sub-warehouses")
    @PreAuthorize("hasAnyRole('ADMIN', 'WAREHOUSE_MANAGER')")
    public ResponseEntity<SubWarehouseResponse> createSubWarehouse(
            @Valid @RequestBody CreateSubWarehouseRequest request) {
        SubWarehouseResponse response = warehouseService.createSubWarehouse(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * List all sub-warehouses, explicitly excluding the Main Warehouse.
     */
    @GetMapping("/sub-warehouses")
    public ResponseEntity<List<WarehouseResponse>> getSubWarehouses() {
        return ResponseEntity.ok(WarehouseMapper.toResponseList(warehouseService.getSubWarehouses()));
    }

    @GetMapping("/me")
    public ResponseEntity<WarehouseResponse> getCurrentUserWarehouse() {
        UUID locationId = tenantLocationAccess.requireAssignedLocation();
        Warehouse warehouse = warehouseService.getByLocationId(locationId);
        return ResponseEntity.ok(WarehouseMapper.toResponse(warehouse));
    }

    @GetMapping("/batches")
    public ResponseEntity<List<WarehouseBatchDto>> getBatchesByLocation(
            @RequestParam(value = "locationId", required = false) UUID locationId) {
        UUID effectiveLocationId = tenantLocationAccess.resolveForRead(locationId);
        return ResponseEntity.ok(warehouseStockService.getBatchesByLocation(effectiveLocationId));
    }

    @GetMapping("/stock/summary")
    public ResponseEntity<List<WarehouseProductSumDto>> getProductStockSummary(
            @RequestParam(value = "locationId", required = false) UUID locationId) {
        UUID effectiveLocationId = tenantLocationAccess.resolveForRead(locationId);
        return ResponseEntity.ok(warehouseStockService.getProductSumsByLocation(effectiveLocationId));
    }

    @GetMapping("/products/master")
    public ResponseEntity<List<WarehouseProductMasterDto>> getMasterProducts(
            @RequestParam(value = "locationId", required = false) UUID locationId) {
        UUID effectiveLocationId = tenantLocationAccess.resolveForRead(locationId);
        return ResponseEntity.ok(warehouseProductService.getMasterProductsWithBatchCounts(effectiveLocationId));
    }

    @GetMapping("/{id:[0-9]+}")
    public ResponseEntity<WarehouseResponse> getWarehouse(@PathVariable Long id) {
        Warehouse warehouse = warehouseService.getById(id);
        return ResponseEntity.ok(WarehouseMapper.toResponse(warehouse));
    }
}
