package com.erp.purchases.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Entity representing a supplier quotation response to an RFQ
 */
@Entity
@Table(name = "rfq_quotation")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RFQQuotation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "quotation_id")
    private Long quotationId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rfq_id", nullable = false)
    private RFQ rfq;

    @Column(name = "supplier_id")
    private Integer supplierId;

    @Column(name = "supplier_name", length = 255)
    private String supplierName;

    @Column(name = "rfq_number", length = 100)
    private String rfqNumber;

    @Column(name = "quotation_date")
    private LocalDate quotationDate;

    @Column(name = "currency", length = 10)
    private String currency;

    @Column(name = "subtotal", precision = 19, scale = 2)
    private BigDecimal subtotal;

    @Column(name = "tax", precision = 19, scale = 2)
    private BigDecimal tax;

    @Column(name = "grand_total", precision = 19, scale = 2)
    private BigDecimal grandTotal;

    @Column(name = "delivery_lead_time_days")
    private Integer deliveryLeadTimeDays;

    @OneToMany(mappedBy = "quotation", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<RFQQuotationItem> items = new ArrayList<>();
}

