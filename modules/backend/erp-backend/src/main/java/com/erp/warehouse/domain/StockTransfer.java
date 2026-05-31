package com.erp.warehouse.domain;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Simplified stock transfer record – tracks quantity moved between warehouses.
 */
@Entity
@Table(name = "stock_transfer")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class StockTransfer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "product_id")
    private java.util.UUID productId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "source_warehouse_id", nullable = false)
    private Warehouse sourceWarehouse;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "destination_warehouse_id")
    private Warehouse destinationWarehouse;

    @Column(name = "destination_inventory_id")
    private java.util.UUID destinationInventoryId;

    @Column(name = "transfer_date", nullable = false)
    private LocalDate transferDate = LocalDate.now();

    @Column(name = "quantity_transferred", nullable = false)
    private Integer quantityTransferred = 0;

    @Column(name = "status", length = 30)
    private String status = "IN_TRANSIT";
}
