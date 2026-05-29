package com.erp.warehouse.controller;

import com.erp.warehouse.domain.Warehouse;
import com.erp.warehouse.dto.CreateWarehouseRequest;
import com.erp.warehouse.dto.DashboardResponse;
import com.erp.warehouse.dto.WarehouseResponse;
import com.erp.warehouse.mapper.WarehouseMapper;
import com.erp.warehouse.service.DashboardService;
import com.erp.warehouse.service.WarehouseService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/warehouse")
@CrossOrigin(origins = "*")
public class WarehouseController {

    private final WarehouseService warehouseService;
    private final DashboardService dashboardService;

    public WarehouseController(WarehouseService warehouseService,
                               DashboardService dashboardService) {
        this.warehouseService = warehouseService;
        this.dashboardService = dashboardService;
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

    @GetMapping("/{id}")
    public ResponseEntity<WarehouseResponse> getWarehouse(@PathVariable Long id) {
        Warehouse warehouse = warehouseService.getById(id);
        return ResponseEntity.ok(WarehouseMapper.toResponse(warehouse));
    }
}
