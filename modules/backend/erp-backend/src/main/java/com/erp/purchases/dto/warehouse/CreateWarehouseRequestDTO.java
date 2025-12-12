package com.erp.purchases.dto.warehouse;

import lombok.Data;

@Data
public class CreateWarehouseRequestDTO {
    private Integer locationId;
    private Integer productId;
    private Integer supplierId;
    private Integer requestedQty;
}
