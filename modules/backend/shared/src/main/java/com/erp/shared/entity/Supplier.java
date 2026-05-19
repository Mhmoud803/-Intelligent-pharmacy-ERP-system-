package com.erp.shared.entity;

import com.erp.shared.config.SupplierStatusConverter;
import com.erp.shared.enums.SupplierStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Supplier entity - shared across inventory and purchases modules
 */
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

    @Column(name = "supplier_name", nullable = false, length = 30)
    private String supplierName;

    @Column(name = "supplier_phone", length = 30)
    private String supplierPhone;

    @Column(name = "supplier_email", length = 30)
    private String supplierEmail;

    @Column(name = "country", length = 30)
    private String country;

    @Column(name = "rating")
    private BigDecimal rating;

    @Column(name = "Currency", length = 30)
    private String currency;

    @Convert(converter = SupplierStatusConverter.class)
    @Column(name = "active_status", columnDefinition = "supplier_active_status_t")
    private SupplierStatus activeStatus = SupplierStatus.ACTIVE;

    @Column(name = "odoo_supplier_id")
    private Long odooSupplierId;

    @Column(name = "tax_id")
    private String taxId;
}
