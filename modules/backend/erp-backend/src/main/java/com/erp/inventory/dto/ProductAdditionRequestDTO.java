package com.erp.inventory.dto;

import com.erp.inventory.entity.ProductAdditionRequestStatus;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
public class ProductAdditionRequestDTO {
    private Long id;
    private Long missingLogId;
    private String requestedName;
    private String description;
    private UUID requestingLocationId;
    private String requestingLocationName;
    private UUID currentAssignedLocationId;
    private UUID resolvedProductId;
    private ProductAdditionRequestStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
