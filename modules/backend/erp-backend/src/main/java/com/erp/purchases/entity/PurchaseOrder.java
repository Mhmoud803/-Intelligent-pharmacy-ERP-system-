package com.erp.purchases.entity;

import com.erp.purchases.enums.PurchaseOrderStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "PurchaseOrder")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PurchaseOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "po_id")
    private Long poId;

    @Column(name = "requested_by")
    private Integer requestedBy;

    @Column(name = "supplier_id")
    private Integer supplierId;

    @Column(name = "po_number")
    private Integer poNumber;

    @Column(name = "order_date")
    private java.time.LocalDate orderDate;

    @Column(name = "expected_date")
    private java.time.LocalDate expectedDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private PurchaseOrderStatus status;

    @Column(name = "total_amount")
    private Integer totalAmount;
}

