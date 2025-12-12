package com.erp.dto.rfq;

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
    private Integer totalAmount;
    private String status;
    private String statusText; // Optional: for localized status
    private LocalDate expectedDate;
    private String warehouse;
    private String paymentTerms;
    private String notes;
    // Frontend expects createdDate, we can map it here or in frontend.
    // Let's add it here to be safe if mapping changes.
    private LocalDate createdDate;
}

