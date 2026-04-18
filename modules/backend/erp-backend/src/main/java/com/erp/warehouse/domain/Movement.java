package com.erp.warehouse.domain;

import com.erp.inventory.entity.Product;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Records product-level movement between warehouses.
 */
@Entity
@Table(name = "movement", indexes = {
        @Index(name = "idx_mv_product", columnList = "product_id"),
        @Index(name = "idx_mv_source_warehouse", columnList = "source_warehouse_id"),
        @Index(name = "idx_mv_dest_warehouse", columnList = "destination_warehouse_id")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Movement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_warehouse_id")
    private Warehouse sourceWarehouse;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "destination_warehouse_id")
    private Warehouse destinationWarehouse;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "quantity_moved", nullable = false)
    private Integer quantityMoved;

    @Column(name = "movement_date", nullable = false)
    private LocalDateTime movementDate = LocalDateTime.now();
}
