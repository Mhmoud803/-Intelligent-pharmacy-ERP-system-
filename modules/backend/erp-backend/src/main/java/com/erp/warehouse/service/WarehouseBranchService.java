package com.erp.warehouse.service;

import com.erp.warehouse.dto.CreateWarehouseBranchRequest;
import com.erp.warehouse.dto.WarehouseBranchDto;

import java.util.List;
import java.util.UUID;

public interface WarehouseBranchService {
    WarehouseBranchDto createInventoryBranch(CreateWarehouseBranchRequest request);
    List<WarehouseBranchDto> getBranches(UUID warehouseId);
}
