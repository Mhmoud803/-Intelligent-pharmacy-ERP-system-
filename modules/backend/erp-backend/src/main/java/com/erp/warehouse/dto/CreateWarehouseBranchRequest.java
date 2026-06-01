package com.erp.warehouse.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CreateWarehouseBranchRequest(
    @NotBlank(message = "Branch name is required")
    String name,
    
    @NotNull(message = "Parent warehouse ID is required")
    UUID parentWarehouseId
) {}
