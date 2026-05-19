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

    @Convert(converter = com.erp.purchases.converter.PurchaseOrderStatusConverter.class)
    @Column(name = "status")
    private PurchaseOrderStatus status;

    @Column(name = "total_amount")
    private Integer totalAmount; // Stored as integer (cents or base currency unit)

    @Column(name = "rfq_id")
    private Long rfqId; // Link to RFQ that generated this PO

    @Transient
    private java.util.List<PurchaseOrderItem> lines;
}

