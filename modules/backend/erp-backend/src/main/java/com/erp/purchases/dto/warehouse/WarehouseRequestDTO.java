package com.erp.purchases.dto.warehouse;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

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
    private Long rfqId; // ID of the created RFQ when request is approved
}
