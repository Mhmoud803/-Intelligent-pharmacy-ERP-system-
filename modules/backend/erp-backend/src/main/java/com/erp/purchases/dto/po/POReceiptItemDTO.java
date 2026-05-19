package com.erp.purchases.dto.po;

import lombok.Data;
import java.time.LocalDate;

@Data
public class POReceiptItemDTO {
    private Long lineId;
    private Integer productId;
    private Integer receivedQuantity;
    private String batchNumber;
    private LocalDate expiryDate;
}
