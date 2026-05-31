package com.erp.purchases.dto.warehouse;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class WarehouseRequestDTO {
    private Long id;
    private String branch;
    private String location;
    private Integer locationId;
    private String requestedBy;
    private String requestDate;
    private Integer totalItems;
    private String totalValue;
    private String priority;
    private String status;
    private Long rfqId; // ID of the created RFQ when request is approved
    
    // Product details
    private UUID productId;
    private String productName;
    private String productSku;
    private Integer requestedQty;
    
    // Supplier details (optional)
    private Integer supplierId;
    private String supplierName;
}
