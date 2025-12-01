package com.erp.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "Supplier")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Supplier {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "supplier_id")
    private Long supplierId;

    @Column(name = "supplier_name", nullable = false, length = 255)
    private String supplierName;

    @Column(name = "supplier_phone", length = 255)
    private String supplierPhone;

    @Column(name = "supplier_email", length = 255)
    private String supplierEmail;

    @Column(name = "country", length = 255)
    private String country;

    @Column(name = "rating")
    private BigDecimal rating;

    @Column(name = "Currency", length = 10)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(name = "Active_status")
    private SupplierStatus activeStatus = SupplierStatus.ACTIVE;

    @OneToMany(mappedBy = "supplier", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<RFQ> rfqs = new ArrayList<>();
}

