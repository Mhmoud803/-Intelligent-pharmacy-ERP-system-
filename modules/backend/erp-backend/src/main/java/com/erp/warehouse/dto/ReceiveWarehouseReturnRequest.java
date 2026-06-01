package com.erp.warehouse.dto;

import lombok.Data;
import java.util.List;
import java.util.UUID;

@Data
public class ReceiveWarehouseReturnRequest {
    private Long transferId;
    private List<WarehouseReturnItemRequest> items;

    @Data
    public static class WarehouseReturnItemRequest {
        private UUID productId;
        private UUID locationId;
        private Integer quantity;
    }
}
