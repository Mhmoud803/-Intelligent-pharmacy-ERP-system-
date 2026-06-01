package com.erp.purchases.dto;

import lombok.Data;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Data
public class PurchaseReturnDTO {
    private Long id;
    private Long poId;
    private Long grId;
    private Long supplierId;
    private LocalDate returnDate;
    private String reason;
    private String status;
    private List<PurchaseReturnItemDTO> items;

    @Data
    public static class PurchaseReturnItemDTO {
        private Long id;
        private UUID productId;
        private UUID locationId;
        private Integer quantity;
    }
}
