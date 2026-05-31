package com.erp.purchases.dto.po;

import lombok.Data;
import java.time.LocalDate;

import java.util.UUID;

@Data
public class POReceiptItemDTO {
    private Long lineId;
    private UUID productId;
    private Integer receivedQuantity;
    private String batchNumber;
    private LocalDate expiryDate;
}
