package com.erp.purchases.dto.rfq;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PODTO {
    private Long poId;
    private Long rfqId;
    private LocalDate orderDate;
    private Long supplierId;
    private String supplierName;
}
