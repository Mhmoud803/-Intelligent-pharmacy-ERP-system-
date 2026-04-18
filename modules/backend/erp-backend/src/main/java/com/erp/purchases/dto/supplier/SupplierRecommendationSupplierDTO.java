package com.erp.purchases.dto.supplier;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SupplierRecommendationSupplierDTO {
    private String name;
    private String supplierId;
    private Double ccScore;
    private Double rating;
}
