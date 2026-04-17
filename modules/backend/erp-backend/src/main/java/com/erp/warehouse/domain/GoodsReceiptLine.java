package com.erp.warehouse.domain;

import com.erp.inventory.entity.Product;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Line item within a goods receipt – one row per product/batch received.
 * ON DELETE CASCADE from goods_receipt.
 */
@Entity
@Table(name = "goods_receipt_line", indexes = {
        @Index(name = "idx_grl_goods_receipt", columnList = "goods_receipt_id"),
        @Index(name = "idx_grl_product", columnList = "product_id")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GoodsReceiptLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "goods_receipt_id", nullable = false)
    private GoodsReceipt goodsReceipt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "batch_number", length = 50)
    private String batchNumber;

    @Column(name = "expiry_date")
    private LocalDate expiryDate;

    @Column(name = "ordered_quantity")
    private Integer orderedQuantity;

    @Column(name = "qty_received", nullable = false)
    private Integer qtyReceived;
}
