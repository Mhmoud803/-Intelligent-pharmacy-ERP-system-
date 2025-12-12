package com.erp.purchases.dto.po;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.util.List;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreatePurchaseOrderDTO {
    private Integer supplierId;
    private LocalDate expectedDate;
    private List<POItemDTO> items;
    private String warehouse;
    private String paymentTerms;
    private String notes;
}
