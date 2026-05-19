package com.erp.purchases.dto.po;

import lombok.Data;
import java.util.List;

@Data
public class POReceiptDTO {
    private Integer locationId; // The warehouse location ID where items are received
    private List<POReceiptItemDTO> items;
}
