package com.erp.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Entity
@Table(name = "SupplierQuotation")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SupplierQuotation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "quotation_id ")
    private Long quotationId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rfq_id", nullable = false)
    private RFQ rfq;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "supplier_id", nullable = false)
    private Supplier supplier;

    @Column(name = "delay_time")
    private Float delayTime;

    // Note: total_amount is not in the original schema, but needed for responses feature
    // Hibernate will add this column when ddl-auto=update
    @Column(name = "total_amount", precision = 15, scale = 2)
    private BigDecimal totalAmount;
}

