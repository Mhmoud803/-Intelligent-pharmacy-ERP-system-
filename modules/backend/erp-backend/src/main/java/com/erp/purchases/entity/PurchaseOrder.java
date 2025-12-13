package com.erp.purchases.entity;

import com.erp.purchases.enums.PurchaseOrderStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "purchase_order")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PurchaseOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "po_id")
    private Long poId;

    @Column(name = "po_number")
    private String poNumber; // Stored as VARCHAR in database (e.g., "PO-1001")

    @Column(name = "order_date")
    private LocalDate orderDate;

    @Column(name = "expected_date")
    private LocalDate expectedDate;

    @Column(name = "supplier_id")
    private Integer supplierId;

    @Column(name = "requested_by")
    private Integer requestedBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 255)
    private PurchaseOrderStatus status;

    @Column(name = "total_amount")
    private Integer totalAmount; // Stored as integer (cents or base currency unit)
}

