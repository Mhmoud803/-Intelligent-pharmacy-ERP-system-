package com.erp.warehouse.dto;

import com.erp.warehouse.enums.WarehouseReturnStatus;
import lombok.Data;

@Data
public class UpdateReturnStatusRequest {
    private WarehouseReturnStatus status;
}
