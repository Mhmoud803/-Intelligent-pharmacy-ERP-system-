package com.erp.purchases.dto.rfq;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RFQDTO {
    private Long rfqId;
    private Long userId;
    private LocalDate createdDate;
    private String status;
    private Long supplierId;
    private String supplierName;
    private List<RFQItemDTO> items = new ArrayList<>();
}
