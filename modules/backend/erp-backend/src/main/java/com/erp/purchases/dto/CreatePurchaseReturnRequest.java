package com.erp.purchases.dto;

import lombok.Data;
import java.util.List;
import java.util.UUID;

@Data
public class CreatePurchaseReturnRequest {
    private Long poId;
    private Long grId;
    private Long supplierId;
    private String reason;
    private List<PurchaseReturnItemRequest> items;

    @Data
    public static class PurchaseReturnItemRequest {
        private UUID productId;
        private UUID locationId;
        private Integer quantity;
    }
}
