package com.erp.purchases.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "purchase_return")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PurchaseReturn {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "return_id")
    private Long id;

    @Column(name = "po_id")
    private Long poId;

    @Column(name = "gr_id")
    private Long grId;

    @Column(name = "supplier_id")
    private Integer supplierId;

    @Column(name = "return_date")
    private LocalDate returnDate = LocalDate.now();

    @Column(name = "reason")
    private String reason;

    @Column(name = "status")
    private String status = "COMPLETED";

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "return_id")
    private List<PurchaseReturnItem> items = new ArrayList<>();
}
