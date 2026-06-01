package com.erp.warehouse.controller;

import com.erp.warehouse.dto.CreateWarehouseBranchRequest;
import com.erp.warehouse.dto.WarehouseBranchDto;
import com.erp.warehouse.service.WarehouseBranchService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/warehouse/branches")
public class WarehouseBranchController {

    private final WarehouseBranchService warehouseBranchService;

    public WarehouseBranchController(WarehouseBranchService warehouseBranchService) {
        this.warehouseBranchService = warehouseBranchService;
    }

    @PostMapping
    public ResponseEntity<WarehouseBranchDto> createBranch(
            @RequestHeader(value = "X-Active-Warehouse-Id", required = false) UUID activeWarehouseId,
            @Valid @RequestBody CreateWarehouseBranchRequest request) {
        
        // Use warehouse ID from header if it wasn't provided in the body (context injection)
        UUID warehouseId = request.parentWarehouseId() != null ? request.parentWarehouseId() : activeWarehouseId;
        
        if (warehouseId == null) {
             return ResponseEntity.badRequest().build();
        }

        CreateWarehouseBranchRequest finalRequest = new CreateWarehouseBranchRequest(request.name(), warehouseId);
        WarehouseBranchDto created = warehouseBranchService.createInventoryBranch(finalRequest);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<List<WarehouseBranchDto>> getBranches(
            @RequestHeader(value = "X-Active-Warehouse-Id", required = false) UUID activeWarehouseId,
            @RequestParam(required = false) UUID warehouseId) {
            
        UUID targetWarehouseId = warehouseId != null ? warehouseId : activeWarehouseId;
        
        if (targetWarehouseId == null) {
            return ResponseEntity.badRequest().build();
        }

        return ResponseEntity.ok(warehouseBranchService.getBranches(targetWarehouseId));
    }
}
