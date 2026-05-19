package com.erp.purchases.dto.po;

import lombok.Data;
import java.util.List;

@Data
public class PurchaseOrderRequestDTO {
    private Integer supplierId;
    private Long rfqId;
    private List<PurchaseOrderItemRequestDTO> items;
}
