package com.erp.purchases.dto.po;

import lombok.Data;
import java.util.List;
import java.util.UUID;

@Data
public class POReceiptDTO {
    private UUID locationId; // The warehouse location ID where items are received
    private List<POReceiptItemDTO> items;
}
