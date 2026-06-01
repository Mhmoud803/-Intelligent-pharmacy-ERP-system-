package com.erp.warehouse.domain;

import com.erp.inventory.entity.Product;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Individual line item within a warehouse transfer.
 * ON DELETE CASCADE from warehouse_transfer.
 */
@Entity
@Table(name = "transfer_item", indexes = {
        @Index(name = "idx_ti_warehouse_transfer", columnList = "warehouse_transfer_id"),
        @Index(name = "idx_ti_product", columnList = "product_id")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TransferItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "warehouse_transfer_id", nullable = false)
    private WarehouseTransfer warehouseTransfer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "batch_number", length = 50)
    private String batchNumber;

    @Column(name = "quantity", nullable = false)
    private Integer quantity;

    /** Quantity requested when the transfer was created. */
    @Column(name = "requested_quantity")
    private Integer requestedQuantity;

    /** Actual quantity dispatched (whole batches; may exceed requested). */
    @Column(name = "dispatched_quantity")
    private Integer dispatchedQuantity;
}
