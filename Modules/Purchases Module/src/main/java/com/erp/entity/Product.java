package com.erp.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "Products")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "product_id")
    private Long productId;

    @Column(name = "name", length = 40)
    private String name;

    @Column(name = "scientific_name", length = 40)
    private String scientificName;

    @Column(name = "cost")
    private Integer cost;

    @Column(name = "selling_price")
    private Integer sellingPrice;

    @Column(name = "Manufacturer", length = 30)
    private String manufacturer;

    @Column(name = "SKU", length = 64)
    private String sku;
}



