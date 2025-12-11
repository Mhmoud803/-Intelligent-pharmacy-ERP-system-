package com.erp.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Entity
@Table(name = "Supplier_Product")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SupplierProduct {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "sup_prod_id")
    private Long supProdId;

    @Column(name = "supplier_id")
    private Integer supplierId;

    @Column(name = "product_id")
    private Integer productId;

    @Column(name = "Price")
    private Integer price;

    @Column(name = "Pack_size")
    private Integer packSize;

    @Column(name = "MOQ")
    private Integer moq;

    @Column(name = "Lead_time_days")
    private Integer leadTimeDays;

    @Column(name = "Last_update")
    private LocalDate lastUpdate;
}



