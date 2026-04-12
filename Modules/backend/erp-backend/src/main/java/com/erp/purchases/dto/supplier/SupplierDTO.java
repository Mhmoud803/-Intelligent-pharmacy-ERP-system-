package com.erp.purchases.dto.supplier;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SupplierDTO {
    private Long id;
    private String supplierName;
    private String supplierPhone;
    private String supplierEmail;
    private String country;
    private BigDecimal rating;
    private String currency;
    private String activeStatus;
}
