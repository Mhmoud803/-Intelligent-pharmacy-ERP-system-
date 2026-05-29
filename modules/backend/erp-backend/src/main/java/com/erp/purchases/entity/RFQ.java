package com.erp.purchases.entity;

import com.erp.shared.enums.RFQStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "request_for_quotation")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RFQ {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "rfq_id")
    private Long rfqId;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "created_date")
    private LocalDate createdDate;

    @Convert(converter = com.erp.purchases.converter.RFQStatusConverter.class)
    @Column(name = "status")
    private RFQStatus status = RFQStatus.DRAFT;

    @OneToMany(mappedBy = "rfq", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<RFQItem> items = new ArrayList<>();

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "rfq_invited_suppliers", joinColumns = @JoinColumn(name = "rfq_id"))
    @Column(name = "supplier_id")
    private java.util.Set<Long> invitedSupplierIds = new java.util.HashSet<>();
}
