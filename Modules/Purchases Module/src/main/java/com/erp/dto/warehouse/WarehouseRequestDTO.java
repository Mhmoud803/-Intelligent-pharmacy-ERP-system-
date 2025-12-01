package com.erp.dto.warehouse;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class WarehouseRequestDTO {
    private Long id;
    private String branch;
    private String location;
    private String requestedBy;
    private String requestDate;
    private Integer totalItems;
    private String totalValue;
    private String priority;
    private String status;
    
    // Product details
    private Integer productId;
    private String productName;
    private Integer quantity;
    private Integer supplierId;
    private String supplierName;
    
    // List of items (for requests with multiple products - future enhancement)
    private List<RequestItemDTO> items;
    
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RequestItemDTO {
        private Integer productId;
        private String productName;
        private Integer quantity;
        private String unitPrice;
        private String totalPrice;
    }
}

