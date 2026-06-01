package com.erp.warehouse.dto;

import lombok.Data;
import java.time.LocalDate;

@Data
public class BatchReceiptRequestDTO {
    private String locationId; // The warehouse location ID
    private LocalDate expiryDate; // Mandatory
    private LocalDate productionDate; // Optional
    private String batchNumber; // Optional (auto-generated if empty)
}
