package com.erp.inventory.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Individual line item within a POS sale transaction.
 * One row per product sold — captures quantity, price at time of sale,
 * and optional batch traceability.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "sale_transaction_item", indexes = {
        @Index(name = "idx_sti_sale", columnList = "sale_id"),
        @Index(name = "idx_sti_product", columnList = "product_id")
})
public class SaleTransactionItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "sale_item_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sale_id", nullable = false)
    private SaleTransaction saleTransaction;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "batch_id")
    private UUID batchId;

    @Column(name = "quantity_sold", nullable = false)
    private Integer quantitySold;

    @Column(name = "unit_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "discount", precision = 10, scale = 2)
    private BigDecimal discount;

    @Column(name = "line_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal lineTotal;
}


