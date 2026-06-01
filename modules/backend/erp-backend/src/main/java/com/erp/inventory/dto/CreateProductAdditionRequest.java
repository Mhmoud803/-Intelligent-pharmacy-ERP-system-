package com.erp.inventory.dto;

import lombok.Data;
import java.util.UUID;

@Data
public class CreateProductAdditionRequest {
    private Long missingLogId;
    private String requestedName;
    private String description;
    private UUID requestingLocationId;
}
