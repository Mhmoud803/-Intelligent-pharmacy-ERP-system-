package com.erp.inventory.dto;

import lombok.Data;
import java.time.LocalDate;
import java.util.UUID;

@Data
public class InventoryBatchDTO {
    private UUID id;
    private String batchNumber;
    private String productName;
    private Integer quantity;
    private LocalDate expiryDate;
    private Integer supplierId;
}
