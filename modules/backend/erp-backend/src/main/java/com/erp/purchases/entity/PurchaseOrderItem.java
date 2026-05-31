package com.erp.purchases.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Entity representing a line item in a Purchase Order
 * Maps to the "PO_items" table in database
 */
@Entity
@Table(name = "\"PO_items\"")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PurchaseOrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "line_id")
    private Long lineId;

    @Column(name = "po_id")
    private Long poId;

    @Column(name = "prod_id")
    private UUID productId;

    @Column(name = "unit_price")
    private Integer unitPrice; // Stored as integer in DB

    @Column(name = "qty_orderd")
    private Integer quantity;

    @Column(name = "discount")
    private BigDecimal discount;

    @Transient
    private java.util.List<Integer> odooTaxIds;
}
