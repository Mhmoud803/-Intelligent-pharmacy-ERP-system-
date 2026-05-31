package com.erp.shared.entity;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Product POJO - shared across inventory and purchases modules
 */
@Getter
@Setter
@NoArgsConstructor
public class Product {
    private Integer id;
    private String name;
    private String barcode;
    private String sku;
    private String scientificName;
    private String description;
    private Integer cost;
    private Integer sellingPrice;
    private Boolean isDrug;
    private Boolean controlledSubstance;
    private Integer measurementUnitId;
}
