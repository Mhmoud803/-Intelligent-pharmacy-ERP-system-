package com.erp.purchases.dto.supplier;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SupplierUpdateRequest {

    @Size(max = 100, message = "Supplier name must not exceed 100 characters")
    private String supplierName;

    @Size(max = 30, message = "Phone must not exceed 30 characters")
    private String supplierPhone;

    @Email(message = "Email must be valid")
    @Size(max = 100, message = "Email must not exceed 100 characters")
    private String supplierEmail;

    @Size(max = 50, message = "Country must not exceed 50 characters")
    private String country;

    @DecimalMin(value = "0.0", message = "Rating must be at least 0")
    @DecimalMax(value = "5.0", message = "Rating must be at most 5")
    private BigDecimal rating;

    @Size(max = 10, message = "Currency must not exceed 10 characters")
    private String currency;
}
