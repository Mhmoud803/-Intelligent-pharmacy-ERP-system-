package com.erp.warehouse.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record WarehouseBranchDto(
    UUID branchId,
    String branchName,
    UUID posId,
    LocalDateTime createdAt
) {}
